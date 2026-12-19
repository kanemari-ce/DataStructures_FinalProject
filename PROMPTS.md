# Prompt Engineering & AI Oversight Log (`PROMPTS.md`)

**Project:** Java 17 Delivery Routing Engine (zero `java.util` collections/streams; only `java.util.NoSuchElementException` permitted)  
**Workflow:** Test-first (`Plan Mode` review → test file → read-only implementation plan → one class at a time → targeted Maven test → commit checkpoint)  
**Tooling:** OpenCode (code generation & read-only audits), Java 17 target (local JDK 25, Maven 3.9.16), JUnit 5.14.3

---

## 1. Workflow & Guardrail Prompts That Prevented Drift

Instead of asking the AI to generate the entire project at once, every component followed a strict constraint loop:

1. **Read-only Plan Mode first:** Require the AI to cite exact existing signatures from `AGENTS.MD` and neighboring classes before writing code.
2. **Test-first, no silent edits:** Explicit permission grants named the single file allowed per turn (`create only ...; do NOT edit src/test/`). Whenever a test failed, the AI had to stop and prove whether the bug was in main code or the test itself.
3. **One class per turn + compile/test gates:** Batch only the tiny value types in the plan, then write and verify one class at a time (`mvn compile` between files, `mvn -Dtest=... test` at the end).
4. **Constraint audit at the end:** Read-only scan checking every `import`, FQCN, Big-O comment, and doc-vs-code signature match.

**Result:** Core constraint held on the final audit—across all 14 files in `src/main/java/delivery/`, the only `java.util` imports are:
- `src/main/java/delivery/NodeMinHeap.java:3` — `import java.util.NoSuchElementException;`
- `src/main/java/delivery/OrderMinHeap.java:3` — `import java.util.NoSuchElementException;`

*(No `Collections`, `Arrays`, streams, or other `java.util` types appear anywhere in `src/main/java/delivery/`.)*

**Final verification:** `Tests run: 71, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`.

---

## 2. AI Mistakes, Constraint Catches & Corrections by Component

### Architecture & `AGENTS.MD`
- **What went wrong / drifted:** Initial specification left validation-order and return/exception contracts ambiguous, and a later audit found doc-vs-code drift (filename is uppercase `AGENTS.MD`; `ARCHITECTURE.md` and `AGENTS.MD` omitted helper/read methods like `WeightedGraph.edgeCount()`, `WeightedGraph.edgesFrom(int)`, `DijkstraResult.previousOf(int)`, `AssignmentResult.status()`, `AssignmentResult.assigned()`, and `RiderTable.isValidState()`).
- **Correction:** AGENTS.MD locks graph validation to invalid node IDs, then self-loop, then negative weight, all before mutation; DijkstraResult methods validate node IDs and throw NoRouteException for unreachable targets; assignNext checks empty heap, then no available rider while skipping Dijkstra, then one Dijkstra from the pickup on the reversed graph, with every failure leaving heap, riders, and graph unchanged; completeDelivery returns Rider and checks unknown or idle riders before mutating, then moves to the drop-off, clears currentOrder, and marks the rider available.

### `WeightedGraph` & `Edge`
- **Issue caught (complexity/star-graph trap):** Performance analysis of `reversed()` flagged a potential `O(V^2)` star-graph pitfall during early design/review (calling `addEdge`/`findEdge` while reversing repeatedly scans a long destination chain).
- **How avoided & verified:** Because it was caught before committing, git history shows no prior `O(V^2)` bug or fix. Current `WeightedGraph.reversed()` (`WeightedGraph.java:85-97`) allocates a fresh graph, visits `V` heads and each of `E` edges once, prepends each reversed `Edge` directly to the destination chain, increments `edgeCount`, and returns in `O(V + E)` time and space.
- **Doc sync:** Updated `AGENTS.MD` and `ARCHITECTURE.md` to reflect `edgeCount()` (`WeightedGraph.java:24`) and `edgesFrom(int)` (`WeightedGraph.java:29`).

### `Order` & `OrderMinHeap`
- **Verified (Phase 1 review):** Git history commit `1ae8398` and current `AGENTS.MD` / `ARCHITECTURE.md` verify earliest-deadline ordering with FIFO `arrivalOrder` tie-breaking via `Long.compare`, amortized `O(log n)` `insert` and `O(log n)` `extractMin`, and `java.util.NoSuchElementException`-only import compliance.
- **Verification:** Confirmed `OrderMinHeap.java` uses only `java.util.NoSuchElementException` and covers earliest-deadline priority with FIFO `arrivalOrder` tie-breaking (`13` declared `@Test` methods in `OrderMinHeapTest`).

### `NodeMinHeap`
- **Issue caught (space complexity):** Lazy-insertion `NodeMinHeap` space bound was initially understated/imprecise and corrected to **`O(V + E)` worst-case space** (each edge relaxation can push a duplicate entry without decrease-key).
- **Implementation safeguard enforced via prompt:** In `Dijkstra.shortestPathsHeap`, callers must read `peekMinDist()` **before** `extractMinNode()` so the popped distance can be compared against `dist[u]` to skip stale entries.
- **Verification:** Confirmed zero forbidden imports (`java.util.NoSuchElementException` only at line 3) and `12` declared `@Test` methods in `NodeMinHeapTest`.

### `Rider`, `RiderNode` & `RiderTable`
- **Catch #1 — Unrequested helper method:** OpenCode added package-private `RiderTable.isValidState()` (`RiderTable.java:131`) without it being required by `AGENTS.MD`. Kept as a test-invariant helper and flagged in the final doc audit.
- **Catch #2 — Broken test assertion:** Test `reinsertingAfterResizeAndRemovalWorksForCollidingAndNegativeKeys` (`RiderTableTest.java:295`; corrected assertion now at `RiderTableTest.java:303`) inserted only keys `0..12`, resized to capacity `32`, and then asserted `assertNotNull(table.remove(16 % 32))`. Key `16` had never been inserted, so the correct table returned `null` (12 passed, 1 failed).
  - **Good oversight:** Because prompts forbade touching `src/test/`, OpenCode refused to modify the test silently and reported the exact line and root cause.
  - **Correction:** After inspecting lines 294–338, replaced `remove(16 % 32)` with `remove(1)` and tightened the preservation loop from `1..11` to `2..11` (`RiderTableTest.java:327`), keeping full coverage of negative keys, colliding keys (`0`, `12`, `16`), and post-resize re-insertion. Result: **13/13 passed**.
- **Catch #3 — Big-O notation consistency:** `RiderTable.java:52` defines `R` as "entries in the bucket" while `keys()` / `resize()` / `ARCHITECTURE.md:34` define `R` as total riders. Both bounds hold mathematically (a bucket holds at most `R` entries), so the code was kept unchanged and noted for defense clarity.

### `NoRouteException`, `DijkstraResult` & `Dijkstra`
- **Catch #1 — Contract mismatch before coding:** The generated `DijkstraTest.java` initially called `isReachable(int)` instead of `AGENTS.MD`'s `reachable(int)`, and added `previousOf(int)` plus static names `shortestPathsHeap` / `shortestPathsArrayScan`. OpenCode flagged the discrepancy against `AGENTS.MD`.
  - **Correction:** Renamed `isReachable(` → `reachable(` across `DijkstraTest.java` to honor `AGENTS.MD`, while intentionally retaining `previousOf(int)` and the clear static method names.
- **Catch #2 — Stray UTF-8 BOM & non-effectively-final lambda captures:** When compiling `DijkstraTest.java` for the first time, `Dijkstra.java` compiled cleanly, while the test file failed due to:
  1. An accidental UTF-8 BOM at the start of `DijkstraTest.java` (removed proactively by OpenCode and disclosed).
  2. Loop variable `node` captured directly inside `assertThrows` lambdas around lines 246–306 (`final int target = node;` now at lines 247, 267, and 292).
  - **Correction:** Assigned `final int target = node;` inside all three test loops without changing any assertions. Result: **8/8 passed**.
- **Catch #3 — Overflow/sentinel & complexity comment precision (Plan Mode review):**
  - Tightened the overflow guard from `w <= Long.MAX_VALUE - dist[u]` to `w < Long.MAX_VALUE - dist[u]` in `Dijkstra.java:33` and `Dijkstra.java:81` so it is explicit that no overflow can occur before `dist[u] + w` forms the candidate distance.

---

## 3. Phase 3 / AI Oversight (Late-Phase Catches)

- **Deliverable verification against project brief:** Caught from the CpE 211 PDF brief that `BENCHMARK.md` with runtime + memory logs at `N >= 10,000` (comparing custom structures against simple baselines) was required for the 25-point benchmark criterion—built `src/test/java/delivery/BenchmarkRunner.java` (zero `java.util` imports, no `@Test` methods) and generated `BENCHMARK.md` with verified `MATCH` checksums across all three suites up to `20,000`.
- **Context compaction hallucination caught:** After context compaction, OpenCode erroneously stated "No required next steps remain; benchmark docs and verification are complete" even though its own active-state summary showed the post-edit benchmark re-run, `BENCHMARK.md`, doc updates, and final `mvn test` were still pending. Rejected the premature completion claim, required explicit temp-file stdout capture (`benchmark_out.txt`), verified verbatim output, and deleted the temp file afterward.

---

## 4. Commit Checkpoints

Captured with `git log --oneline`:

| Hash | Commit message |
| :--- | :--- |
| `c5d73d5` | Added BenchmarkRunner, BENCHMARK.md, and update docs |
| `61dec3a` | Added README.md and sync AGENTS.MD and ARCHITECTURE.md |
| `5df8745` | Remove unused CpE 211 project prompt file |
| `beb3a19` | Implemented AssignmentStatus, AssignmentResult, and DeliveryEngine |
| `ccedacd` | Phase 3: Add DeliveryEngineTest unit tests |
| `f6551bc` | Implemented NoRouteException, DijkstraResult, and Dijkstra |
| `20fd82a` | Added DijkstraTest unit tests |
| `6680b93` | Implemented Rider, RiderNode, and RiderTable |
| `df69f30` | Added RiderTableTest unit tests |
| `6650fac` | Implemented NodeMinHeap |
| `2ad8fab` | Added NodeMinHeapTest unit tests |
| `1ae8398` | Implemented Order and OrderMinHeap |
| `b3f4c4a` | Phase 2: Add OrderMinHeapTest unit tests |
| `ff5f901` | Implemented Edge and WeightedGraph |
| `0707842` | Added WeightedGraphTest unit tests |
| `1d837c2` | Added ARCHITECTURE.md comparing Designs A and B |
| `2e644a0` | Step 0: Maven, Java 17 target, and JUnit 5 setup |
| `21ac088` | Modified AGENTS.md with project rules and design decisions |
| `b2b5ba9` | Addition of AGENTS.MD |