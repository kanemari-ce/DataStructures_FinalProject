package delivery;

public final class DijkstraResult {
    private final int source;
    private final int nodeCount;
    private final long[] distances;
    private final int[] previous;

    // O(1) time, O(1) space
    DijkstraResult(int source, int nodeCount, long[] distances, int[] previous) {
        this.source = source;
        this.nodeCount = nodeCount;
        this.distances = distances;
        this.previous = previous;
    }

    // O(1) time
    public int source() {
        return source;
    }

    // O(1) time
    public int nodeCount() {
        return nodeCount;
    }

    // O(1) time
    public boolean reachable(int target) {
        validateTarget(target);
        return distances[target] != Long.MAX_VALUE;
    }

    // O(1) time
    public long distanceTo(int target) {
        validateTarget(target);
        if (distances[target] == Long.MAX_VALUE) {
            throw new NoRouteException("Target node is unreachable: " + target);
        }
        return distances[target];
    }

    // O(1) time
    public int previousOf(int target) {
        validateTarget(target);
        return previous[target];
    }

    // O(pathLength) time, worst-case O(V) time; O(pathLength) space for the returned array, worst-case O(V), with O(1) extra working space
    public int[] pathTo(int target) {
        validateTarget(target);
        if (distances[target] == Long.MAX_VALUE) {
            throw new NoRouteException("Target node is unreachable: " + target);
        }

        int length = 0;
        int current = target;
        while (current != -1) {
            length++;
            current = previous[current];
        }

        int[] path = new int[length];
        current = target;
        for (int index = length - 1; index >= 0; index--) {
            path[index] = current;
            current = previous[current];
        }
        return path;
    }

    // O(1) time
    private void validateTarget(int target) {
        if (target < 0 || target >= nodeCount) {
            throw new IllegalArgumentException("Invalid target node: " + target);
        }
    }
}
