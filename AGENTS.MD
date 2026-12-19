# AGENTS.MD

## Project Overview

CpE 211 final project: a delivery routing engine in Java. Nodes are intersections or hubs, edges are roads weighted by travel time in minutes. Orders have an ID, pickup node, drop-off node, deadline and arrival order. Riders have an ID, location and status (available or busy). The engine takes the order with the earliest deadline, assigns the available rider with the shortest travel time to its pickup, and updates statuses. Roads can be one-way and their weights can change with traffic. Each rider carries one order at a time.

## Core Rules
- Language: Java. Tests use JUnit 5.
- In src/main, implement these from scratch: weighted graph (adjacency list), binary min-heap, hash table (separate chaining, with resizing) and Dijkstra's algorithm.
- Do NOT use java.util collections (PriorityQueue, HashMap, HashSet, TreeMap, ArrayList, LinkedList, ArrayDeque), Collections, streams or third-party libraries in core logic. Use arrays and our own node classes.
- Negative edge weights must be rejected. Zero weights are allowed. An unreachable destination means "no route".
- Keep code simple and commented with the Big-O of each method, because I must explain every line in an oral defense.

## Workflow Rules
- Work on one class at a time.
- Explain your plan before writing code, and wait for my approval.
- Never edit files in src/test unless I ask.
- Ask me when a requirement is unclear instead of guessing.

## Project Structure
- src/main/java: core implementations and the engine
- src/test/java: JUnit tests
- Root docs on disk: README.md, AGENTS.MD, ARCHITECTURE.md, BENCHMARK.md, PROMPTS.md

## Build and Test Commands
- Build: `mvn compile`
- Run all tests: `mvn test`
- Run one test class: `mvn -Dtest=OrderMinHeapTest test`
- Run benchmark: `mvn test-compile` then `java -cp "target/classes;target/test-classes" delivery.BenchmarkRunner`

## Design Decisions (Standing Rules)

### Java, Build, and Package
- Use Java 17.
- Use Maven as the build tool.
- Tests use JUnit 5.
- Use one Java package only: `delivery`.
- Main sources live in `src/main/java/delivery`.
- Test sources live in `src/test/java/delivery`.

### Core Logic Constraints
- Implement the weighted graph, min-heaps, hash tables and Dijkstra from scratch.
- Do not use `java.util` collections, `Collections`, streams or third-party libraries in core logic.
- Use arrays and our own node classes in core logic.

### Type Rules
- Node IDs, order IDs and rider IDs are `int`.
- Edge weights are `int` minutes.
- Distances, deadlines and arrival order are `long`.
- Compare long values with `Long.compare`; never subtract long values to compare them.

### Graph Rules
- The graph has a fixed node count `V` given at construction.
- Valid node IDs are `0..V-1`.
- Edges are stored as an adjacency-list chain of `Edge` objects with `to`, `weight` and `next`.
- There is at most one directed edge per ordered pair `(u, v)`.
- `addEdge(u, v, weight)` overwrites the weight when the edge already exists and does not change the edge count.
- `updateEdgeWeight(u, v, weight)` throws `IllegalArgumentException` when the edge is missing.
- `removeEdge(u, v)` returns `true` when an edge was removed and `false` otherwise.
- `reversed()` returns a graph with every directed edge reversed.
- `public int edgeCount()` returns the number of stored directed edges; `public Edge edgesFrom(int node)` returns the outgoing `Edge` chain for a valid node.
- Self-loops, negative weights and invalid node IDs throw `IllegalArgumentException`.
- Validation order is invalid node IDs, self-loop, then negative weight; validation happens before any change.
- Zero-weight edges are allowed.

### Dijkstra Rules
- Provide `Dijkstra.shortestPathsHeap(WeightedGraph, int)` and `Dijkstra.shortestPathsArrayScan(WeightedGraph, int)`.
- Both Dijkstra versions return `DijkstraResult`.
- `DijkstraResult` stores private `long[] distances`, where `Long.MAX_VALUE` means unreachable.
- `DijkstraResult` stores private `int[] previous`, where `-1` means no predecessor.
- `DijkstraResult` exposes `source()`, `nodeCount()`, `reachable(int target)`, `distanceTo(int target)`, `public int previousOf(int target)` and `pathTo(int target)`.
- `distanceTo(node)` and `pathTo(node)` throw `NoRouteException`, an unchecked exception, when the node is unreachable.
- Invalid node IDs passed to `DijkstraResult` methods throw `IllegalArgumentException`.
- Relax only when `dist[u] + w < dist[v]`.
- Never relax from an unreachable node.
- Heap-based Dijkstra uses a separate primitive `NodeMinHeap` with lazy insertion.

### OrderMinHeap Rules
- The binary min-heap for orders is `OrderMinHeap`, backed by an array of `Order`.
- `OrderMinHeap` orders orders by deadline, then arrival order, with lower values first.
- Operations: `insert`, `extractMin`, `peekMin`, `size`, `isEmpty` and package-private `isValidHeap`.
- Both `extractMin` and `peekMin` throw `NoSuchElementException` when the heap is empty.

### Hash Table Rules
- Use separate typed hash tables: `RiderTable` maps `int` to `Rider`; `OrderTable` maps `int` to `Order` only if needed.
- Do not use generics in the hash tables.
- Use separate chaining with our own `Node` class.
- Hash keys with `Math.floorMod`.
- Default capacity is `16`.
- The constructor accepts a capacity, which must be at least `1`.
- Use named constants for capacity and resize settings.
- Double capacity when `size * 4 > capacity * 3` after inserting a new key.
- Overwriting an existing key never resizes.
- Never shrink capacity.
- Operations: `put`, `get`, `containsKey`, `remove`, `size`, `isEmpty`, `capacity`, `keys()` and package-private `isValidState()`.

### Arrival Order Rules
- Arrival order is a `long` sequence number assigned by the engine on submit, starting at `0`.
- Arrival order only breaks deadline ties in the heap.

### Engine Rules
- Assignment is a single operation, not a time-aware simulation.
- `assignNext()` returns an immutable `AssignmentResult`.
- `AssignmentStatus` values are `ASSIGNED`, `NO_ORDERS`, `NO_AVAILABLE_RIDER` and `PICKUP_UNREACHABLE`.
- `AssignmentResult` objects are built through static factories and expose `public AssignmentStatus status()` and `public boolean assigned()`.
- `order()`, `rider()` and `travelTime()` throw `IllegalStateException` unless the status is `ASSIGNED`.
- `assignNext()` checks in this order: empty heap, then no available rider while skipping Dijkstra, then one Dijkstra from the pickup on the reversed graph.
- Rider ties go to the lower rider ID.
- If the top order cannot be assigned, the engine stops.
- Every failure leaves the heap, riders and graph unchanged.

### Rider Lifecycle Rules
- Assignment sets the rider busy and sets `currentOrder`, but does not change the rider's location.
- The only release method is `public Rider completeDelivery(int riderId)`.
- `completeDelivery` throws `IllegalArgumentException` for an unknown rider ID.
- `completeDelivery` throws `IllegalStateException` if the rider is not busy.
- Validation happens before mutation.
- After validation, `completeDelivery` sets the rider's location to the order's drop-off node, clears `currentOrder` and sets the rider available.
