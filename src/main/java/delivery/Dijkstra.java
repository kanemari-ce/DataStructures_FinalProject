package delivery;

public final class Dijkstra {
    // O(1) time
    private Dijkstra() {
    }

    // O((V + E) log V) time, O(V + E) worst-case space; log E = O(log V) for simple directed graphs,
    // and NodeMinHeap doubling resizes contribute O(E) total copy work amortized into O((V + E) log V)
    public static DijkstraResult shortestPathsHeap(WeightedGraph graph, int source) {
        validateInputs(graph, source);

        int nodeCount = graph.nodeCount();
        long[] dist = createDistances(nodeCount, source);
        int[] prev = createPrevious(nodeCount);
        NodeMinHeap heap = new NodeMinHeap();
        heap.insert(source, 0L);

        while (!heap.isEmpty()) {
            long poppedDist = heap.peekMinDist();
            int u = heap.extractMinNode();

            if (poppedDist != dist[u]) {
                continue;
            }
            if (dist[u] == Long.MAX_VALUE) {
                continue;
            }

            Edge edge = graph.edgesFrom(u);
            while (edge != null) {
                int w = edge.weight();
                if (w < Long.MAX_VALUE - dist[u]) {
                    long candidate = dist[u] + w;
                    int v = edge.to();
                    if (candidate < dist[v]) {
                        dist[v] = candidate;
                        prev[v] = u;
                        heap.insert(v, candidate);
                    }
                }
                edge = edge.next();
            }
        }

        return new DijkstraResult(source, nodeCount, dist, prev);
    }

    // O(V^2 + E) = O(V^2) time for simple directed graphs (each node visited at most once, each edge relaxed at most once), O(V) space
    public static DijkstraResult shortestPathsArrayScan(WeightedGraph graph, int source) {
        validateInputs(graph, source);

        int nodeCount = graph.nodeCount();
        long[] dist = createDistances(nodeCount, source);
        int[] prev = createPrevious(nodeCount);
        boolean[] visited = new boolean[nodeCount];

        for (int count = 0; count < nodeCount; count++) {
            int u = -1;
            for (int node = 0; node < nodeCount; node++) {
                if (visited[node]) {
                    continue;
                }
                if (dist[node] == Long.MAX_VALUE) {
                    continue;
                }
                if (u == -1 || dist[node] < dist[u]) {
                    u = node;
                }
            }

            if (u == -1) {
                break;
            }

            visited[u] = true;

            Edge edge = graph.edgesFrom(u);
            while (edge != null) {
                int w = edge.weight();
                if (w < Long.MAX_VALUE - dist[u]) {
                    long candidate = dist[u] + w;
                    int v = edge.to();
                    if (!visited[v] && candidate < dist[v]) {
                        dist[v] = candidate;
                        prev[v] = u;
                    }
                }
                edge = edge.next();
            }
        }

        return new DijkstraResult(source, nodeCount, dist, prev);
    }

    // O(1) time
    private static void validateInputs(WeightedGraph graph, int source) {
        if (graph == null) {
            throw new IllegalArgumentException("Graph cannot be null.");
        }
        if (source < 0 || source >= graph.nodeCount()) {
            throw new IllegalArgumentException("Invalid source node: " + source);
        }
    }

    // O(V) time, O(V) space
    private static long[] createDistances(int nodeCount, int source) {
        long[] dist = new long[nodeCount];
        for (int i = 0; i < nodeCount; i++) {
            dist[i] = Long.MAX_VALUE;
        }
        dist[source] = 0L;
        return dist;
    }

    // O(V) time, O(V) space
    private static int[] createPrevious(int nodeCount) {
        int[] prev = new int[nodeCount];
        for (int i = 0; i < nodeCount; i++) {
            prev[i] = -1;
        }
        return prev;
    }
}
