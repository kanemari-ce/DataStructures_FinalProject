# Delivery Routing Engine

## Overview

Java 17 delivery routing engine built from scratch with arrays and custom node classes. The graph models one-way roads as weighted directed edges; orders have pickup/drop-off nodes, deadlines, and arrival order; riders have an ID, location, and availability status.

`assignNext()` is a single assignment operation: it takes the earliest-deadline order (arrival order breaks ties), skips unavailable riders, runs one Dijkstra search from the pickup on a reversed graph, assigns the closest available rider (lower rider ID breaks distance ties), and leaves the order queued if the pickup is unreachable. Riders are released explicitly with `completeDelivery(riderId)`, which moves the rider to the order's drop-off node.

Core logic uses no `java.util` collections, no streams, and no third-party libraries.

## Environment, Build, and Test

- Java: 17 target
- Build tool: Maven
- Tests: JUnit 5

```bash
mvn compile
mvn test
mvn -Dtest=<TestClass> test
```

Verified current `mvn test` result:

```text
Tests run: 71, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Per-class counts: `DeliveryEngineTest` 11, `DijkstraTest` 8, `NodeMinHeapTest` 12, `OrderMinHeapTest` 13, `RiderTableTest` 13, `SetupTest` 1, `WeightedGraphTest` 13.

## Benchmarks

Exact compile/run commands:

```bash
mvn test-compile
java -cp "target/classes;target/test-classes" delivery.BenchmarkRunner
```

`src/test/java/delivery/BenchmarkRunner.java` maps to Maven's `tests/` source layout; it has no `@Test` methods, so Surefire does not run it with `mvn test`.

See [BENCHMARK.md](BENCHMARK.md) for the raw printed output and analysis.

## Architecture Summary

See [ARCHITECTURE.md](ARCHITECTURE.md) for design trade-offs and Big-O analysis.

| Class | Role |
| :--- | :--- |
| `Edge` | Directed road edge with `to`, `weight`, and `next`; package-private mutators. |
| `WeightedGraph` | Fixed-size adjacency-list graph with add/update/remove/`reversed()`. |
| `Order` | Immutable order data: ID, pickup, drop-off, deadline, arrival order. |
| `OrderMinHeap` | Array min-heap of `Order`, ordered by deadline then arrival order. |
| `NodeMinHeap` | Primitive `(node, distance)` min-heap with lazy insertion for Dijkstra. |
| `Rider` | Rider ID, location, availability, and current order. |
| `RiderNode` | Separate-chaining node used by `RiderTable`. |
| `RiderTable` | `int`-to-`Rider` hash table with chaining, resizing, and `keys()`. |
| `NoRouteException` | Unchecked exception for unreachable Dijkstra targets. |
| `DijkstraResult` | Distances, predecessors, reachability checks, and path reconstruction. |
| `Dijkstra` | Heap-based and array-scan shortest-path implementations. |
| `AssignmentStatus` | Status values: assigned, no orders, no available rider, unreachable pickup. |
| `AssignmentResult` | Immutable assignment/failure result built through static factories. |
| `DeliveryEngine` | Owns orders/riders and coordinates assignment and delivery completion. |

## Constraint Compliance

- The only `java.util` imports in `src/main/java/delivery/` are `java.util.NoSuchElementException` in `NodeMinHeap.java` and `OrderMinHeap.java`.
- No `java.util` collections, `Arrays`, streams, `Collections`, or third-party libraries are used in core logic.
- Long comparisons use `Long.compare`; unreachable distances use `Long.MAX_VALUE`; negative edge weights are rejected.

## Docs Index

- [README.md](README.md)
- [AGENTS.MD](AGENTS.MD)
- [ARCHITECTURE.md](ARCHITECTURE.md)
- [BENCHMARK.md](BENCHMARK.md)
- [PROMPTS.md](PROMPTS.md)
