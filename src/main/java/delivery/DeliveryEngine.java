package delivery;

public class DeliveryEngine {
    private final WeightedGraph graph;
    private final OrderMinHeap orderQueue;
    private final RiderTable riderTable;
    private long nextArrivalOrder;

    // O(1) time, O(1) space (constant default capacities)
    public DeliveryEngine(WeightedGraph graph) {
        if (graph == null) {
            throw new IllegalArgumentException("Graph cannot be null.");
        }
        this.graph = graph;
        this.orderQueue = new OrderMinHeap();
        this.riderTable = new RiderTable();
        this.nextArrivalOrder = 0L;
    }

    // Amortized O(log n) time (worst-case O(n) on OrderMinHeap resize), O(1) amortized extra space
    public void submitOrder(int id, int pickupNode, int dropOffNode, long deadline) {
        validateNodeId(pickupNode);
        validateNodeId(dropOffNode);

        Order order = new Order(id, pickupNode, dropOffNode, deadline, nextArrivalOrder);
        orderQueue.insert(order);
        nextArrivalOrder++;
    }

    // Amortized O(1) expected time (O(R) worst-case without resize, O(C + R) on resize)
    public void addRider(Rider rider) {
        if (rider == null) {
            throw new IllegalArgumentException("Rider cannot be null.");
        }
        validateNodeId(rider.location());
        if (riderTable.containsKey(rider.id())) {
            throw new IllegalArgumentException("Duplicate rider ID: " + rider.id());
        }
        riderTable.put(rider.id(), rider);
    }

    // O((V + E) log V + C + R) expected time (C = O(R) here since riders are never removed, beyond the constant default bucket count),
    // O((V + E) log V + C + R^2) worst-case time if all riders collide in one bucket, and O(V + E + R) space
    // (counting reversed graph, Dijkstra structures, and riderIds). Early exits: O(1) for NO_ORDERS;
    // O(C + R) expected / O(C + R^2) worst-case for NO_AVAILABLE_RIDER.
    public AssignmentResult assignNext() {
        if (orderQueue.isEmpty()) {
            return AssignmentResult.failure(AssignmentStatus.NO_ORDERS);
        }

        int[] riderIds = riderTable.keys();
        if (!hasAvailableRider(riderIds)) {
            return AssignmentResult.failure(AssignmentStatus.NO_AVAILABLE_RIDER);
        }

        Order order = orderQueue.peekMin();
        DijkstraResult result = Dijkstra.shortestPathsHeap(graph.reversed(), order.pickupNode());

        Rider bestRider = null;
        long bestTravelTime = Long.MAX_VALUE;
        for (int i = 0; i < riderIds.length; i++) {
            Rider rider = riderTable.get(riderIds[i]);
            if (rider == null || !rider.isAvailable()) {
                continue;
            }
            int riderLocation = rider.location();
            if (!result.reachable(riderLocation)) {
                continue;
            }

            long distance = result.distanceTo(riderLocation);
            if (bestRider == null || distance < bestTravelTime
                    || (distance == bestTravelTime && rider.id() < bestRider.id())) {
                bestRider = rider;
                bestTravelTime = distance;
            }
        }

        if (bestRider == null) {
            return AssignmentResult.failure(AssignmentStatus.PICKUP_UNREACHABLE);
        }

        Order assignedOrder = orderQueue.extractMin();
        bestRider.assignOrder(assignedOrder);
        return AssignmentResult.assigned(assignedOrder, bestRider, bestTravelTime);
    }

    // O(1) expected time, O(R) worst-case time
    public Rider completeDelivery(int riderId) {
        Rider rider = riderTable.get(riderId);
        if (rider == null) {
            throw new IllegalArgumentException("Unknown rider ID: " + riderId);
        }
        if (rider.isAvailable() || rider.currentOrder() == null) {
            throw new IllegalStateException("Rider is not busy: " + riderId);
        }

        rider.completeDelivery();
        return rider;
    }

    // O(1) time
    private void validateNodeId(int nodeId) {
        if (nodeId < 0 || nodeId >= graph.nodeCount()) {
            throw new IllegalArgumentException("Invalid node ID: " + nodeId);
        }
    }

    // O(C + R) expected time, O(C + R^2) worst-case time if all riders collide in one bucket
    private boolean hasAvailableRider(int[] riderIds) {
        for (int i = 0; i < riderIds.length; i++) {
            Rider rider = riderTable.get(riderIds[i]);
            if (rider != null && rider.isAvailable()) {
                return true;
            }
        }
        return false;
    }
}
