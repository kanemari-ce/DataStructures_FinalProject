package delivery;

public final class Edge {
    private final int to;
    private int weight;
    private Edge next;

    // O(1) time
    Edge(int to, int weight, Edge next) {
        this.to = to;
        this.weight = weight;
        this.next = next;
    }

    // O(1) time
    public int to() {
        return to;
    }

    // O(1) time
    public int weight() {
        return weight;
    }

    // O(1) time
    public Edge next() {
        return next;
    }

    // O(1) time
    void setWeight(int weight) {
        this.weight = weight;
    }

    // O(1) time
    void setNext(Edge next) {
        this.next = next;
    }
}
