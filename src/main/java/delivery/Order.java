package delivery;

public final class Order {
    private final int id;
    private final int pickupNode;
    private final int dropOffNode;
    private final long deadline;
    private final long arrivalOrder;

    // O(1) time
    public Order(int id, int pickupNode, int dropOffNode, long deadline, long arrivalOrder) {
        this.id = id;
        this.pickupNode = pickupNode;
        this.dropOffNode = dropOffNode;
        this.deadline = deadline;
        this.arrivalOrder = arrivalOrder;
    }

    // O(1) time
    public int id() {
        return id;
    }

    // O(1) time
    public int pickupNode() {
        return pickupNode;
    }

    // O(1) time
    public int dropOffNode() {
        return dropOffNode;
    }

    // O(1) time
    public long deadline() {
        return deadline;
    }

    // O(1) time
    public long arrivalOrder() {
        return arrivalOrder;
    }
}
