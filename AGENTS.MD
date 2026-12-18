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
- src/test/java: JUnit tests, data generator and benchmarks
- README.md, ARCHITECTURE.md, BENCHMARK.md, PROMPTS.md at the root

## Build and Test Commands
- Build: `mvn compile`
- Run all tests: `mvn test`
- Run one test class: `mvn -Dtest=MinHeapTest test`