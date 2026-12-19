package delivery;

public class Rider {
    private final int id;
    private int location;
    private boolean available;
    private Order currentOrder;

    // O(1) time
    public Rider(int id, int locationNode) {
        this.id = id;
        this.location = locationNode;
        this.available = true;
        this.currentOrder = null;
    }

    // O(1) time
    public int id() {
        return id;
    }

    // O(1) time
    public int location() {
        return location;
    }

    // O(1) time
    public boolean isAvailable() {
        return available;
    }

    // O(1) time
    public Order currentOrder() {
        return currentOrder;
    }

    // O(1) time
    void assignOrder(Order order) {
        this.currentOrder = order;
        this.available = false;
    }

    // O(1) time
    void completeDelivery() {
        this.location = this.currentOrder.dropOffNode();
        this.currentOrder = null;
        this.available = true;
    }
}
