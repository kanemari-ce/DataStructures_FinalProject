package delivery;

public class WeightedGraph {
    private final int nodeCount;
    private final Edge[] heads;
    private int edgeCount;

    // O(V) time, O(V) space
    public WeightedGraph(int nodeCount) {
        if (nodeCount < 0) {
            throw new IllegalArgumentException("Node count cannot be negative.");
        }
        this.nodeCount = nodeCount;
        this.heads = new Edge[nodeCount];
        this.edgeCount = 0;
    }

    // O(1) time
    public int nodeCount() {
        return nodeCount;
    }

    // O(1) time
    public int edgeCount() {
        return edgeCount;
    }

    // O(1) time
    public Edge edgesFrom(int node) {
        validateNode(node);
        return heads[node];
    }

    // O(outDegree(from)) time, O(1) extra space
    public void addEdge(int from, int to, int weight) {
        validateEndpoints(from, to);
        validateWeight(weight);

        Edge existing = findEdge(from, to);
        if (existing != null) {
            existing.setWeight(weight);
            return;
        }

        heads[from] = new Edge(to, weight, heads[from]);
        edgeCount++;
    }

    // O(outDegree(from)) time
    public void updateEdgeWeight(int from, int to, int weight) {
        validateEndpoints(from, to);
        validateWeight(weight);

        Edge edge = findEdge(from, to);
        if (edge == null) {
            throw new IllegalArgumentException("Edge does not exist.");
        }
        edge.setWeight(weight);
    }

    // O(outDegree(from)) time
    public boolean removeEdge(int from, int to) {
        validateEndpoints(from, to);

        Edge previous = null;
        Edge current = heads[from];
        while (current != null) {
            if (current.to() == to) {
                if (previous == null) {
                    heads[from] = current.next();
                } else {
                    previous.setNext(current.next());
                }
                current.setNext(null);
                edgeCount--;
                return true;
            }
            previous = current;
            current = current.next();
        }
        return false;
    }

    // O(V + E) time, O(V + E) space
    public WeightedGraph reversed() {
        WeightedGraph reversed = new WeightedGraph(nodeCount);
        for (int from = 0; from < nodeCount; from++) {
            Edge current = heads[from];
            while (current != null) {
                reversed.heads[current.to()] =
                        new Edge(from, current.weight(), reversed.heads[current.to()]);
                reversed.edgeCount++;
                current = current.next();
            }
        }
        return reversed;
    }

    // O(1) time
    private void validateNode(int node) {
        if (node < 0 || node >= nodeCount) {
            throw new IllegalArgumentException("Invalid node ID: " + node);
        }
    }

    // O(1) time
    private void validateEndpoints(int from, int to) {
        validateNode(from);
        validateNode(to);
        if (from == to) {
            throw new IllegalArgumentException("Self-loops are not allowed.");
        }
    }

    // O(1) time
    private void validateWeight(int weight) {
        if (weight < 0) {
            throw new IllegalArgumentException("Edge weight cannot be negative.");
        }
    }

    // O(outDegree(from)) time
    private Edge findEdge(int from, int to) {
        Edge current = heads[from];
        while (current != null) {
            if (current.to() == to) {
                return current;
            }
            current = current.next();
        }
        return null;
    }
}
