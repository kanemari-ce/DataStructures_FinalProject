# Benchmark Results

These results come only from the full contents of `benchmark_out.txt`, produced by the exact commands below.

## Raw verified output

```text
=== Reproduction ===
mvn test-compile
java -cp "target/classes;target/test-classes" delivery.BenchmarkRunner

=== Environment ===
OS: Windows 11 10.0
CPU identifier: AMD64 Family 25 Model 117 Stepping 2, AuthenticAMD
CPU architecture: amd64; logical processors: 16
Java version: 25.0.2
Runtime version: 25.0.2+10-LTS-69
JVM: Java HotSpot(TM) 64-Bit Server VM 25.0.2+10-LTS-69
Heap initial bytes: 260046848
Heap max bytes: 4097835008
Heap notes: delta = totalMemory()-freeMemory() after best-effort System.gc() + 50 ms; approximate, retained structures stay reachable until measured.
Layout note: BenchmarkRunner.java lives in src/test/java/delivery/ by Maven convention for test-only helpers; it has no @Test methods.
Timing note: median ms over 3 trials; single trial only when the first trial exceeds 2000 ms.
Speedup = baseline / custom; values above 1.00 mean the custom structure or algorithm is faster.
Warmup complete (excluded from reported timings). checksum=5705879844847398234

=== Routing Benchmark (N = V nodes, source = 0; median ms and median heap delta) ===
Custom = Dijkstra.shortestPathsHeap; baseline = Dijkstra.shortestPathsArrayScan.
Graph       V       E     Heap ms   Scan ms   Speedup   Heap KiB   Scan KiB   Trials heap/scan   Heap checksum          Scan checksum          Match
sparse    500    2000    0.55      0.48      0.87      48.09      54.79      3/3                915407213679036746    915407213679036746    MATCH
sparse    2000   8000    1.51      2.01      1.33      219.38     219.0      3/3                -8513801576566757278  -8513801576566757278  MATCH
sparse    5000   20000   1.31      10.03     7.64      549.52     549.34     3/3                -327180882356112562   -327180882356112562   MATCH
sparse    10000  40000   2.73      35.89     13.17     1099.19    1098.58    3/3                6552729619671767738   6552729619671767738   MATCH
sparse    20000  80000   4.48      134.78    30.12     2207.51    2301.78    3/3                -8107582651114993436  -8107582651114993436  MATCH
dense     200    9900    0.03      0.14      4.76      235.09     235.72     3/3                430644107100635617    430644107100635617    MATCH
dense     500    62250   0.28      0.26      0.96      1474.61    1473.22    3/3                -7679585634893802831  -7679585634893802831  MATCH
dense     1000   249500  0.36      0.41      1.15      6399.07    5867.15    3/3                56341011055794922     56341011055794922     MATCH

=== Prioritization Benchmark (N = order requests; insert N then extract N; median ms and median heap delta) ===
Custom = OrderMinHeap; baseline = unsorted Order[] with linear min scan.
N        Heap ms   Array ms   Speedup   Heap KiB   Array KiB   Trials heap/array   Heap checksum          Array checksum          Match
1000     0.35      1.91       5.42      48.98      50.83       3/3                 8678627684371613241   8678627684371613241    MATCH
5000     1.13      10.99      9.7       267.16     254.54      3/3                 4404680247080494833   4404680247080494833    MATCH
10000    1.38      56.11      40.62     496.67     470.86      3/3                 -9034427571733697481  -9034427571733697481   MATCH
20000    3.11      445.99     143.58    993.29     941.7       3/3                 8205824805175464317   8205824805175464317    MATCH

=== State Tracking Benchmark (N = riders; insert N then look up N; median ms and median heap delta) ===
Custom = RiderTable; baseline = unsorted Rider[] with linear lookup.
N        Table ms   Array ms   Speedup   Table KiB   Array KiB   Trials table/array   Table checksum         Array checksum         Match
1000     0.4        3.49       8.76      69.88       43.02       3/3                  -5904089473507923601   -5904089473507923601   MATCH
5000     1.12       7.17       6.41      345.88      215.23      3/3                  5004414461056995455    5004414461056995455    MATCH
10000    0.38       25.41      67.11     653.8       392.15      3/3                  -8934135849288841797   -8934135849288841797   MATCH
20000    0.4        104.73     260.32    1307.55     784.27      3/3                  -7464031379048180213   -7464031379048180213   MATCH
Benchmark complete.
```

## Environment and verification

- OS: Windows 11 10.0.
- CPU identifier: AMD64 Family 25 Model 117 Stepping 2, AuthenticAMD.
- Architecture: amd64; logical processors: 16.
- Java version: 25.0.2; runtime 25.0.2+10-LTS-69.
- JVM: Java HotSpot(TM) 64-Bit Server VM 25.0.2+10-LTS-69.
- Heap initial bytes: 260046848; heap max bytes: 4097835008.
- Warmup checksum: `5705879844847398234`.
- All three sections are present: routing with sparse and dense graphs, prioritization, and state tracking.
- All printed comparison rows show `MATCH`; custom and baseline checksums agree in every row.
- Every comparison row used `3/3` trials; no row triggered the single-trial `> 2000 ms` fallback.

## 1. Routing benchmark

`N = V nodes`, with source node `0`. Sparse graphs use `E = 4V`. Dense graphs use the printed `V`/`E` counts from the `(u + v) % 4 == 0` generator. Custom = `Dijkstra.shortestPathsHeap`; baseline = `Dijkstra.shortestPathsArrayScan`. Speedup is baseline / custom.

Runtime and speedup:

| Shape | N = V nodes | V | E | Heap ms | Array-scan ms | Speedup |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| sparse | 500 | 500 | 2000 | 0.55 | 0.48 | 0.87 |
| sparse | 2000 | 2000 | 8000 | 1.51 | 2.01 | 1.33 |
| sparse | 5000 | 5000 | 20000 | 1.31 | 10.03 | 7.64 |
| sparse | 10000 | 10000 | 40000 | 2.73 | 35.89 | 13.17 |
| sparse | 20000 | 20000 | 80000 | 4.48 | 134.78 | 30.12 |
| dense | 200 | 200 | 9900 | 0.03 | 0.14 | 4.76 |
| dense | 500 | 500 | 62250 | 0.28 | 0.26 | 0.96 |
| dense | 1000 | 1000 | 249500 | 0.36 | 0.41 | 1.15 |

Heap-delta memory log:

| Shape | N = V nodes | V | E | Heap KiB delta | Array-scan KiB delta |
| :--- | ---: | ---: | ---: | ---: | ---: |
| sparse | 500 | 500 | 2000 | 48.09 | 54.79 |
| sparse | 2000 | 2000 | 8000 | 219.38 | 219.0 |
| sparse | 5000 | 5000 | 20000 | 549.52 | 549.34 |
| sparse | 10000 | 10000 | 40000 | 1099.19 | 1098.58 |
| sparse | 20000 | 20000 | 80000 | 2207.51 | 2301.78 |
| dense | 200 | 200 | 9900 | 235.09 | 235.72 |
| dense | 500 | 500 | 62250 | 1474.61 | 1473.22 |
| dense | 1000 | 1000 | 249500 | 6399.07 | 5867.15 |

Big-O vs. empirical trend: heap Dijkstra is `O((V + E) log V)` and array-scan Dijkstra is `O(V^2 + E)`. With sparse `E = 4V`, the scan's `V^2` term dominates increasingly: speedup goes from `0.87` at `V = 500` to `30.12` at `V = 20000`. The small first sparse row being below `1.00` is consistent with heap setup overhead at tiny sizes. Dense graphs have printed `E` values near `V^2 / 4`, so both algorithms process a quadratic edge count and the heap's log factor narrows the advantage; the printed dense speedups are `4.76`, `0.96`, and `1.15`, showing sub-millisecond noise around parity. The dense generator also leaves only one residue class reachable from source `0`, so array scan breaks early after visiting reachable nodes.

## 2. Prioritization benchmark

`N = order requests`. Each row inserts all `N` orders, then extracts all `N`. Custom = `OrderMinHeap`; baseline = unsorted `Order[]` with linear min scan. Speedup is baseline / custom.

Runtime and speedup:

| N = order requests | Heap ms | Array ms | Speedup |
| ---: | ---: | ---: | ---: |
| 1000 | 0.35 | 1.91 | 5.42 |
| 5000 | 1.13 | 10.99 | 9.7 |
| 10000 | 1.38 | 56.11 | 40.62 |
| 20000 | 3.11 | 445.99 | 143.58 |

Heap-delta memory log:

| N = order requests | Heap KiB delta | Array KiB delta |
| ---: | ---: | ---: |
| 1000 | 48.98 | 50.83 |
| 5000 | 267.16 | 254.54 |
| 10000 | 496.67 | 470.86 |
| 20000 | 993.29 | 941.7 |

Big-O vs. empirical trend: `OrderMinHeap` has amortized `O(log N)` insert and extract, or `O(N log N)` total. The unsorted array has `O(N)` insert but scans for the minimum on every extract, giving `O(N^2)` total extraction. The printed speedup rises from `5.42` at `N = 1000` to `143.58` at `N = 20000`, matching the expected asymptotic split. Heap and array deltas stay close because both retain the same `Order` objects plus an `Order[]` backing structure.

## 3. State tracking benchmark

`N = riders`. Each row inserts all `N` riders, then looks up all `N` in reverse insertion order. Custom = `RiderTable`; baseline = unsorted `Rider[]` with linear lookup. Speedup is baseline / custom.

Runtime and speedup:

| N = riders | Table ms | Array ms | Speedup |
| ---: | ---: | ---: | ---: |
| 1000 | 0.4 | 3.49 | 8.76 |
| 5000 | 1.12 | 7.17 | 6.41 |
| 10000 | 0.38 | 25.41 | 67.11 |
| 20000 | 0.4 | 104.73 | 260.32 |

Heap-delta memory log:

| N = riders | Table KiB delta | Array KiB delta |
| ---: | ---: | ---: |
| 1000 | 69.88 | 43.02 |
| 5000 | 345.88 | 215.23 |
| 10000 | 653.8 | 392.15 |
| 20000 | 1307.55 | 784.27 |

Big-O vs. empirical trend: `RiderTable.get()` is `O(1)` expected and `O(R)` worst-case for one bucket chain, while unsorted-array lookup is `O(R)` per query. Over `N` lookups, expected totals are `O(N)` versus `O(N^2)`, matching the printed speedup rising to `260.32` at `N = 20000`. The `6.41` speedup at `N = 5000` is lower than the `8.76` speedup at `N = 1000`, consistent with sub-millisecond timing noise. The table uses more heap than the array, for example `1307.55 KiB` versus `784.27 KiB` at `N = 20000`, because it stores bucket references and chain nodes in addition to riders.

## JVM GC and heap caveats

- Heap deltas are `totalMemory()-freeMemory()` readings after best-effort `System.gc()` plus `50 ms`; they are approximate, not exact allocation counts.
- `System.gc()` is only a suggestion, and JIT compilation or heap growth can move `totalMemory()` between readings.
- Retained graph/result or heap/array/table structures stay reachable until the after-reading.
- Timings use `System.nanoTime()`, warmup is excluded, and checksums are printed so computations are not discarded.
- Small sub-millisecond rows are sensitive to scheduling and JIT noise.

## Reproduction

`src/test/java/delivery/BenchmarkRunner.java` maps to Maven's `tests/` source layout; it has no `@Test` methods, so Surefire does not run it with `mvn test`.

Exact commands:

```bash
mvn test-compile
java -cp "target/classes;target/test-classes" delivery.BenchmarkRunner
```
