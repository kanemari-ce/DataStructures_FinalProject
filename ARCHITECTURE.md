# Architecture & Trade-off Analysis

## 1. Problem Definition & Constraints

- **What the app does:** This is a Java delivery routing engine. Intersections and hubs are numbered nodes, and one-way roads are directed edges weighted by travel time in whole minutes (which can change with traffic). Orders have an ID, pickup node, drop-off node, deadline, and arrival order. Riders have an ID, a current location, and a status (available or busy), and each rider can carry only one order at a time.

- **How assignments work:** There is no clock or live simulation. Calling `assignNext()` assigns just one waiting order—the one with the earliest deadline (ties go to whichever arrived first)—to the closest available rider (ties go to the lower rider ID), then stops. A rider becomes available again only when `completeDelivery(riderId)` is called, which also moves the rider to that order's drop-off node. The immutable result is built through static factories and exposes `public AssignmentStatus status()`, `public boolean assigned()`, `order()`, `rider()` and `travelTime()`.

- **Core rules:** The map is created with a fixed number of nodes (`0` to `V - 1`). All IDs and road weights are `int`, while total distances, deadlines, and arrival order are `long` so values stay exact without decimal rounding issues. Zero-minute roads are allowed, while negative weights, self-loops (a road from a node to itself), and invalid node IDs are rejected. All core data structures must be built from scratch using arrays and custom node classes, without `java.util` collections (like `HashMap` or `PriorityQueue`), streams, or third-party libraries.


## 2. Competing Data Structure Architectures

### Design A (Chosen): Adjacency List + Binary Min-Heaps + Separate-Chaining Hash Table

- **Road map (`WeightedGraph`):** Uses an adjacency list—an array of size `V`, where each slot holds a linked chain of `Edge` objects (`to`, `weight`, `next`) for only the roads that actually leave that intersection. No memory is wasted on missing roads. Duplicate directed edges overwrite the existing weight, and one-way routing from riders to a pickup uses `reversed()` to build a temporary flipped copy of the map. Public accessors are `public int edgeCount()` and `public Edge edgesFrom(int node)`.
- **Order queue (`OrderMinHeap`):** A binary min-heap stored inside an array of `Order` objects that doubles when full. It keeps the order with the earliest deadline at the top (ties go to the lower arrival order) so adding or pulling the next order stays fast even when thousands of orders are waiting.
- **Routing helper (`NodeMinHeap`) and `Dijkstra`:** `Dijkstra.shortestPathsHeap(WeightedGraph, int)` uses a separate primitive min-heap holding `(node, distance)` pairs with lazy insertion. When a faster path to an intersection is found, Dijkstra simply inserts the new pair instead of searching the heap to update the old one; later, it checks `peekMinDist()` before removing an entry and skips any outdated ("stale") entry. `Dijkstra.shortestPathsArrayScan(WeightedGraph, int)` is also included for benchmarking. Both return `DijkstraResult`, which stores private `long[] distances` and `int[] previous` arrays and exposes `source()`, `nodeCount()`, `reachable(int target)`, `distanceTo(int target)`, `public int previousOf(int target)` and `pathTo(int target)`.
- **Rider lookup (`RiderTable`):** A custom separate-chaining hash table mapping `int` rider IDs to `Rider` objects using `RiderNode` chains (no generics). It picks a bucket with `Math.floorMod(key, capacity)` so IDs always map to a valid index, starts at a default capacity of `16` (with a constructor option for custom sizes), and doubles its buckets whenever inserting a new key would push the load over `0.75` (`(size + 1) * 4 > capacity * 3`). Overwriting an existing key never resizes, and the table never shrinks. Package-private `isValidState()` checks bucket integrity for tests. A separate `OrderTable` is intentionally skipped because orders are never looked up or canceled by ID.

### Design B (Alternative): Adjacency Matrix + Unsorted Arrays

- **Road map (`WeightedGraphMatrix`):** Uses a `V x V` grid (`int[V][V]`) storing the travel time between every possible pair of intersections. A special sentinel value (such as `-1`) marks missing roads so they are not confused with `0`-minute roads.
- **Order storage (`OrderStore`):** Stores waiting orders in an unsorted dynamic array. Adding a new order just appends it to the end, but taking the next order requires scanning the entire array to find the earliest deadline (and arrival order), then removing it with a swap-remove.
- **Rider storage (`RiderStore`):** Stores riders in an unsorted dynamic array. Looking up a rider by ID, checking for duplicates, or updating a rider's status requires scanning the array from start to finish.
- **Routing:** Uses array-scan Dijkstra directly on the matrix. Unlike Design A, it does not have to allocate a reversed copy of the map—to see which roads lead *into* intersection `x`, it can read down column `x` (`matrix[v][x]`) instead of across row `x`.

## 3. Big-O Time & Space Comparison

Notation:
- `V` = number of intersections (nodes)
- `E` = number of one-way roads (directed edges)
- `O` = number of waiting orders
- `R` = number of registered riders. Inline `RiderTable.java` lookup comments reuse `R` for the current bucket-chain length; that length is always bounded above by the total rider count.
- `C` = number of buckets in `RiderTable`

### Time Complexity

| Operation | Design A (Chosen) | Design B (Alternative) |
| :--- | :--- | :--- |
| Add order (`submitOrder`) | `O(log O)` amortized (`O(O)` when heap array grows) | `O(1)` amortized (`O(O)` when array grows) |
| Next order (`extractMin` / select min) | `O(log O)` (`O(1)` if empty) | `O(O)` (full scan + `O(1)` swap-remove) |
| Add rider (`addRider`, includes duplicate check) | `O(1)` average amortized (`O(C + R)` on resize; `O(R)` worst on collisions) | `O(R)` (linear scan for duplicates) |
| Rider lookup (`get` / `containsKey`) | `O(1)` average / `O(R)` worst | `O(R)` |
| Rider status update (`completeDelivery`) | `O(1)` average / `O(R)` worst (update itself is `O(1)`) | `O(R)` (update itself is `O(1)`) |
| Edge add / update / remove | `O(outDegree(u))` (`O(V)` worst) | `O(1)` |
| Routing — heap-based Dijkstra | `O((V + E) log V)` | N/A |
| Routing — array-scan Dijkstra | `O(V^2 + E)` = `O(V^2)` | `O(V^2)` |
| Full `assignNext()` expected (with routing) | `O(C + R + (V + E) log V + log O)` | `O(O + R + V^2)` |
| Full `assignNext()` worst case, single-bucket collision | `O(C + R^2 + (V + E) log V + log O)` | `O(O + R + V^2)` |

Note on inline code comments: `DeliveryEngine.java` uses shorter comments than this table. `submitOrder` says `n` instead of `O`; `assignNext` omits `+ log O` for `extractMin()`; and `hasAvailableRider` lists `O(C + R)` expected / `O(C + R^2)` worst-case even though `riderTable.keys()` already performs the `O(C)` bucket scan inside `assignNext()`. The table above is the defense-ready accounting.

### Space Complexity

| Component | Design A (Chosen) | Design B (Alternative) |
| :--- | :--- | :--- |
| Road map (graph) | `O(V + E)` (`V` list heads + `E` edge nodes) | `O(V^2)` (`int[V][V]` grid) |
| Waiting orders | `O(O)` (backing array + `Order` objects) | `O(O)` (backing array + `Order` objects) |
| Riders | `O(C + R)` (`C` buckets + `R` chain nodes and `Rider` objects) | `O(R)` (backing array + `Rider` objects) |
| Dijkstra workspace + result | `O(V + E)` worst for lazy heap (`O(V)` for array scan) | `O(V)` |
| Extra temporary space inside `assignNext()` | `O(V + E + R)` (`reversed()` copy + lazy heap + `keys()` array) | `O(V)` reading `matrix[v][x]` directly (`O(V^2)` if copying the matrix) |
| Total persistent memory | `O(V + E + O + C + R)` | `O(V^2 + O + R)` |

## 4. Critique of Both Proposals

### Where Design B Falls Short
- **Huge memory usage on big maps:** At `V = 10,000` intersections, an `int[V][V]` grid holds 100 million entries. At 4 bytes per `int`, that is 400,000,000 bytes (about 400 MB) raw before Java's row-array overhead. At `V = 20,000`, it jumps to 1,600,000,000 bytes (about 1.6 GB)—and doubles if a reversed copy is allocated—even when most cells are empty "no road" markers.
- **Slow routing on sparse road networks:** Real road maps have far fewer roads than `V^2`, so scanning every possible pair (`O(V^2)`) wastes work compared to following only existing roads with heap-based Dijkstra (`O((V + E) log V)`).
- **Poor scaling for busy queues and fleets:** Every assignment scans all waiting orders (`O(O)`), and every rider lookup, duplicate check, or completion scans all riders (`O(R)`).

### Where Design B Actually Wins
- **Very dense graphs (`E` close to `V^2`):** If nearly every intersection connects directly to every other intersection, edge updates in the matrix are instant (`O(1)`), and array-scan Dijkstra (`O(V^2)`) actually beats Design A's lazy-heap Dijkstra (`O(V^2 log V)`) by a `log V` factor.
- **No reversed copy needed:** Reading down a column (`matrix[v][x]`) finds incoming roads directly, avoiding the extra `O(V^2)` copy (though it jumps across rows in memory instead of reading straight across one row).
- **Simple appends and small datasets:** Dropping a new order onto the end of an unsorted array is `O(1)` amortized (faster than a heap's `O(log O)` insert). If `V`, `O`, and `R` all stay small, Design B is simpler and uses very little code.

### Weaknesses & Trade-offs of Design A
- **Hash collisions:** If many rider IDs land in the same bucket (for example, multiples of 16 when capacity is 16), `RiderTable` degrades to a long chain and lookups become `O(R)` instead of `O(1)`.
- **The star-graph trap:** Even on a sparse map with only `E = V - 1` roads, edge operations are `O(outDegree(u))`, not guaranteed `O(1)`. If one central hub owns almost every outgoing road, updating or removing a road leaving that hub still scans up to `V - 1` edges.
- **Repeated `reversed()` copy:** Calling `graph.reversed()` on every `assignNext()` allocates and discards a fresh `O(V + E)` graph copy each time.
- **Stale entries in `NodeMinHeap`:** Lazy insertion is simpler than decrease-key, but it can push up to `E` entries into the heap on large maps, increasing worst-case Dijkstra space to `O(V + E)` instead of `O(V)`.
- **No hash table shrinking:** `RiderTable` never shrinks after removals. In normal engine use this is fine because `DeliveryEngine` never deletes riders (so `C = O(R)` stays true), but heavy direct deletions on `RiderTable` would leave `C` much larger than `R` and slow down `keys()`.
- **Head-of-line blocking:** If the earliest-deadline order has an unreachable pickup, `assignNext()` stops and returns `PICKUP_UNREACHABLE` instead of skipping ahead to try the next order.
- **No arbitrary order lookup or cancel:** Because `OrderMinHeap` is a plain heap (not indexed) and `OrderTable` is omitted, looking up or canceling a waiting order by ID is not supported.

## 5. Final Choice & Justification

I chose **Design A** because delivery road networks are sparse and large, and the project benchmarks need to handle workloads of at least `N = 10,000`. Design A keeps memory proportional to the actual roads, orders, and riders (`O(V + E + O + C + R)`), prevents Design B's 400 MB to 1.6 GB matrix footprint, and keeps order extraction (`O(log O)`), rider lookup (`O(1)` average), and sparse shortest-path routing (`O((V + E) log V)`) fast as the workload grows. To keep the code clean, bug-resistant, and easy to explain line by line during the oral defense, I kept a few deliberate simplifications: a fixed node count `V`, overwriting duplicate directed edges, lazy insertion in `NodeMinHeap` instead of decrease-key, a plain `OrderMinHeap` instead of an indexed heap, deterministic tie-breaking, and a single-assignment workflow instead of a timed simulation.