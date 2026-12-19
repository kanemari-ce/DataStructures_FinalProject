package delivery;

public final class AssignmentResult {
    private final AssignmentStatus status;
    private final Order order;
    private final Rider rider;
    private final long travelTime;

    // O(1) time
    private AssignmentResult(AssignmentStatus status, Order order, Rider rider, long travelTime) {
        this.status = status;
        this.order = order;
        this.rider = rider;
        this.travelTime = travelTime;
    }

    // O(1) time
    public static AssignmentResult assigned(Order order, Rider rider, long travelTime) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null.");
        }
        if (rider == null) {
            throw new IllegalArgumentException("Rider cannot be null.");
        }
        if (travelTime < 0) {
            throw new IllegalArgumentException("Travel time cannot be negative.");
        }
        return new AssignmentResult(AssignmentStatus.ASSIGNED, order, rider, travelTime);
    }

    // O(1) time
    public static AssignmentResult failure(AssignmentStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null.");
        }
        if (status == AssignmentStatus.ASSIGNED) {
            throw new IllegalArgumentException("Failure status cannot be ASSIGNED.");
        }
        return new AssignmentResult(status, null, null, -1L);
    }

    // O(1) time
    public AssignmentStatus status() {
        return status;
    }

    // O(1) time
    public boolean assigned() {
        return status == AssignmentStatus.ASSIGNED;
    }

    // O(1) time
    public Order order() {
        if (!assigned()) {
            throw new IllegalStateException("Result does not contain an order.");
        }
        return order;
    }

    // O(1) time
    public Rider rider() {
        if (!assigned()) {
            throw new IllegalStateException("Result does not contain a rider.");
        }
        return rider;
    }

    // O(1) time
    public long travelTime() {
        if (!assigned()) {
            throw new IllegalStateException("Result does not contain a travel time.");
        }
        return travelTime;
    }
}
