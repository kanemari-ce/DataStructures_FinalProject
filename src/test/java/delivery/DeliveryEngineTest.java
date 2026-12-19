package delivery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeliveryEngineTest {

    @Test
    void constructorRejectsNullGraph() {
        assertThrows(IllegalArgumentException.class, () -> new DeliveryEngine(null));
    }

    @Test
    void submitOrderRejectsOutOfRangeNodes() {
        WeightedGraph graph = new WeightedGraph(3);
        DeliveryEngine engine = new DeliveryEngine(graph);

        assertThrows(IllegalArgumentException.class, () -> engine.submitOrder(1, -1, 2, 10L));
        assertThrows(IllegalArgumentException.class, () -> engine.submitOrder(2, 3, 2, 10L));
        assertThrows(IllegalArgumentException.class, () -> engine.submitOrder(3, 0, -1, 10L));
        assertThrows(IllegalArgumentException.class, () -> engine.submitOrder(4, 0, 3, 10L));

        Rider rider = new Rider(10, 0);
        graph.addEdge(0, 1, 1);
        engine.addRider(rider);
        engine.submitOrder(5, 0, 1, 100L);

        AssignmentResult result = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, result.status());
        assertTrue(result.assigned());
        assertEquals(5, result.order().id());
        assertSame(rider, result.rider());
    }

    @Test
    void addRiderRejectsNullOutOfRangeAndDuplicateId() {
        WeightedGraph graph = new WeightedGraph(3);
        DeliveryEngine engine = new DeliveryEngine(graph);

        assertThrows(IllegalArgumentException.class, () -> engine.addRider(null));

        Rider negativeLocation = new Rider(1, -1);
        assertThrows(IllegalArgumentException.class, () -> engine.addRider(negativeLocation));

        Rider outOfRangeLocation = new Rider(2, 3);
        assertThrows(IllegalArgumentException.class, () -> engine.addRider(outOfRangeLocation));

        Rider first = new Rider(5, 0);
        engine.addRider(first);

        Rider duplicateIdDifferentLocation = new Rider(5, 1);
        assertThrows(IllegalArgumentException.class, () -> engine.addRider(duplicateIdDifferentLocation));

        engine.submitOrder(100, 0, 1, 50L);
        graph.addEdge(0, 0 + 1, 1);
        AssignmentResult result = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, result.status());
        assertSame(first, result.rider());
    }

    @Test
    void noOrdersFailureLeavesStateUntouched() {
        WeightedGraph graph = new WeightedGraph(2);
        DeliveryEngine engine = new DeliveryEngine(graph);
        Rider rider = new Rider(1, 0);
        engine.addRider(rider);

        AssignmentResult result = engine.assignNext();

        assertEquals(AssignmentStatus.NO_ORDERS, result.status());
        assertFalse(result.assigned());
        assertThrows(IllegalStateException.class, () -> result.order());
        assertThrows(IllegalStateException.class, () -> result.rider());
        assertThrows(IllegalStateException.class, () -> result.travelTime());
        assertTrue(rider.isAvailable());
        assertNull(rider.currentOrder());
        assertEquals(0, rider.location());

        graph.addEdge(0, 1, 4);
        engine.submitOrder(7, 0, 1, 10L);
        AssignmentResult after = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, after.status());
        assertEquals(7, after.order().id());
        assertSame(rider, after.rider());
        assertEquals(0L, after.travelTime());
    }

    @Test
    void noAvailableRiderLeavesOrderPendingUntilRiderFreed() {
        WeightedGraph graph = new WeightedGraph(3);
        graph.addEdge(0, 1, 2);
        graph.addEdge(1, 2, 3);
        graph.addEdge(2, 1, 3);
        graph.addEdge(1, 0, 2);
        DeliveryEngine engine = new DeliveryEngine(graph);

        engine.submitOrder(1, 1, 2, 100L);
        AssignmentResult noRider = engine.assignNext();

        assertEquals(AssignmentStatus.NO_AVAILABLE_RIDER, noRider.status());
        assertFalse(noRider.assigned());
        assertThrows(IllegalStateException.class, () -> noRider.order());
        assertThrows(IllegalStateException.class, () -> noRider.rider());
        assertThrows(IllegalStateException.class, () -> noRider.travelTime());

        Rider rider = new Rider(10, 0);
        engine.addRider(rider);
        AssignmentResult assigned = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, assigned.status());
        assertEquals(1, assigned.order().id());
        assertSame(rider, assigned.rider());
        assertEquals(2L, assigned.travelTime());
        assertFalse(rider.isAvailable());
        assertEquals(1, rider.currentOrder().id());

        engine.submitOrder(2, 0, 2, 50L);
        AssignmentResult busy = engine.assignNext();
        assertEquals(AssignmentStatus.NO_AVAILABLE_RIDER, busy.status());
        assertFalse(busy.assigned());
        assertFalse(rider.isAvailable());
        assertEquals(1, rider.currentOrder().id());

        Rider completed = engine.completeDelivery(10);
        assertSame(rider, completed);
        assertTrue(rider.isAvailable());
        assertNull(rider.currentOrder());
        assertEquals(2, rider.location());

        AssignmentResult afterFree = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, afterFree.status());
        assertEquals(2, afterFree.order().id());
        assertSame(rider, afterFree.rider());
        assertEquals(5L, afterFree.travelTime());
    }

    @Test
    void pickupUnreachableUsesReversedGraphAndLeavesStateUntouched() {
        WeightedGraph graph = new WeightedGraph(2);
        graph.addEdge(0, 1, 5);
        DeliveryEngine engine = new DeliveryEngine(graph);
        Rider rider = new Rider(1, 1);
        engine.addRider(rider);
        engine.submitOrder(99, 0, 1, 10L);

        AssignmentResult unreachable = engine.assignNext();

        assertEquals(AssignmentStatus.PICKUP_UNREACHABLE, unreachable.status());
        assertFalse(unreachable.assigned());
        assertThrows(IllegalStateException.class, () -> unreachable.order());
        assertThrows(IllegalStateException.class, () -> unreachable.rider());
        assertThrows(IllegalStateException.class, () -> unreachable.travelTime());
        assertTrue(rider.isAvailable());
        assertNull(rider.currentOrder());
        assertEquals(1, rider.location());

        graph.addEdge(1, 0, 7);
        AssignmentResult assigned = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, assigned.status());
        assertEquals(99, assigned.order().id());
        assertSame(rider, assigned.rider());
        assertEquals(7L, assigned.travelTime());
        assertFalse(rider.isAvailable());
        assertEquals(99, rider.currentOrder().id());
    }

    @Test
    void asymmetricDirectedTravelTimeUsesRiderToPickupPath() {
        WeightedGraph graph = new WeightedGraph(3);
        graph.addEdge(0, 1, 1);
        graph.addEdge(1, 2, 1);
        graph.addEdge(2, 0, 100);
        DeliveryEngine engine = new DeliveryEngine(graph);
        Rider rider = new Rider(5, 0);
        engine.addRider(rider);
        engine.submitOrder(1, 2, 0, 10L);

        AssignmentResult result = engine.assignNext();

        assertEquals(AssignmentStatus.ASSIGNED, result.status());
        assertEquals(2L, result.travelTime());
        assertEquals(2, result.order().pickupNode());
        assertSame(rider, result.rider());
    }

    @Test
    void priorityAndTieBreakingFollowDeadlineThenArrivalOrder() {
        WeightedGraph graph = new WeightedGraph(3);
        graph.addEdge(0, 1, 1);
        graph.addEdge(1, 0, 1);
        graph.addEdge(1, 2, 1);
        graph.addEdge(2, 1, 1);
        DeliveryEngine engine = new DeliveryEngine(graph);
        Rider rider = new Rider(1, 1);
        engine.addRider(rider);

        engine.submitOrder(10, 1, 2, 200L);
        engine.submitOrder(11, 1, 0, 100L);
        engine.submitOrder(12, 1, 2, 100L);

        AssignmentResult first = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, first.status());
        assertEquals(11, first.order().id());
        assertEquals(0L, first.travelTime());

        Rider completedFirst = engine.completeDelivery(1);
        assertEquals(0, completedFirst.location());
        assertTrue(completedFirst.isAvailable());

        AssignmentResult second = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, second.status());
        assertEquals(12, second.order().id());
        assertEquals(1L, second.travelTime());

        engine.completeDelivery(1);
        AssignmentResult third = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, third.status());
        assertEquals(10, third.order().id());
        assertEquals(1L, third.travelTime());
    }

    @Test
    void riderSelectionUsesClosestThenLowerIdAndSkipsBusyRiders() {
        WeightedGraph graph = new WeightedGraph(4);
        graph.addEdge(0, 1, 1);
        graph.addEdge(1, 0, 1);
        graph.addEdge(0, 2, 2);
        graph.addEdge(2, 0, 2);
        graph.addEdge(0, 3, 1);
        graph.addEdge(3, 0, 1);
        graph.addEdge(2, 3, 1);
        graph.addEdge(3, 2, 1);
        DeliveryEngine engine = new DeliveryEngine(graph);

        Rider rider20 = new Rider(20, 1);
        Rider rider10 = new Rider(10, 3);
        Rider rider30 = new Rider(30, 2);
        engine.addRider(rider20);
        engine.addRider(rider10);
        engine.addRider(rider30);

        engine.submitOrder(1, 0, 1, 10L);
        AssignmentResult first = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, first.status());
        assertSame(rider10, first.rider());
        assertEquals(1, first.order().id());
        assertEquals(1L, first.travelTime());

        engine.submitOrder(2, 0, 1, 20L);
        AssignmentResult second = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, second.status());
        assertSame(rider20, second.rider());
        assertEquals(2, second.order().id());
        assertEquals(1L, second.travelTime());
        assertFalse(rider10.isAvailable());
        assertFalse(rider20.isAvailable());
        assertTrue(rider30.isAvailable());

        engine.submitOrder(3, 0, 1, 30L);
        AssignmentResult third = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, third.status());
        assertSame(rider30, third.rider());
        assertEquals(3, third.order().id());
        assertEquals(2L, third.travelTime());
    }

    @Test
    void completeDeliveryValidatesAndRoutesFromDropOff() {
        WeightedGraph graph = new WeightedGraph(4);
        graph.addEdge(0, 1, 2);
        graph.addEdge(1, 0, 2);
        graph.addEdge(1, 2, 5);
        graph.addEdge(2, 1, 5);
        graph.addEdge(2, 3, 1);
        graph.addEdge(3, 2, 1);
        DeliveryEngine engine = new DeliveryEngine(graph);
        Rider rider = new Rider(7, 0);
        engine.addRider(rider);

        assertThrows(IllegalArgumentException.class, () -> engine.completeDelivery(999));
        assertThrows(IllegalStateException.class, () -> engine.completeDelivery(7));
        assertTrue(rider.isAvailable());
        assertNull(rider.currentOrder());
        assertEquals(0, rider.location());

        engine.submitOrder(50, 1, 2, 10L);
        AssignmentResult assigned = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, assigned.status());
        assertSame(rider, assigned.rider());
        assertEquals(2L, assigned.travelTime());
        assertFalse(rider.isAvailable());
        assertEquals(50, rider.currentOrder().id());
        assertEquals(0, rider.location());

        Rider completed = engine.completeDelivery(7);
        assertSame(rider, completed);
        assertTrue(rider.isAvailable());
        assertNull(rider.currentOrder());
        assertEquals(2, rider.location());

        assertThrows(IllegalStateException.class, () -> engine.completeDelivery(7));
        assertEquals(2, rider.location());

        engine.submitOrder(51, 3, 0, 20L);
        AssignmentResult next = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, next.status());
        assertEquals(51, next.order().id());
        assertSame(rider, next.rider());
        assertEquals(1L, next.travelTime());
    }

    @Test
    void multiOrderEndToEndFlowHandlesCompletionsAndNewRoads() {
        WeightedGraph graph = new WeightedGraph(5);
        graph.addEdge(0, 1, 1);
        graph.addEdge(1, 0, 1);
        graph.addEdge(1, 2, 1);
        graph.addEdge(2, 1, 1);
        graph.addEdge(2, 3, 2);
        graph.addEdge(3, 2, 2);
        DeliveryEngine engine = new DeliveryEngine(graph);

        Rider riderA = new Rider(1, 0);
        Rider riderB = new Rider(2, 3);
        engine.addRider(riderA);
        engine.addRider(riderB);

        engine.submitOrder(100, 1, 2, 50L);
        engine.submitOrder(101, 4, 0, 10L);
        engine.submitOrder(102, 2, 0, 10L);

        AssignmentResult first = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, first.status());
        assertEquals(102, first.order().id());
        assertSame(riderA, first.rider());
        assertEquals(2L, first.travelTime());

        AssignmentResult second = engine.assignNext();
        assertEquals(AssignmentStatus.PICKUP_UNREACHABLE, second.status());
        assertTrue(riderA.isAvailable() == false);
        assertTrue(riderB.isAvailable());
        assertNull(riderB.currentOrder());

        engine.completeDelivery(1);
        assertEquals(0, riderA.location());
        assertTrue(riderA.isAvailable());

        AssignmentResult third = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, third.status());
        assertEquals(100, third.order().id());
        assertSame(riderA, third.rider());
        assertEquals(1L, third.travelTime());

        AssignmentResult stillBlocked = engine.assignNext();
        assertEquals(AssignmentStatus.PICKUP_UNREACHABLE, stillBlocked.status());
        assertTrue(riderB.isAvailable());
        assertFalse(riderA.isAvailable());

        graph.addEdge(3, 4, 4);
        AssignmentResult fourth = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, fourth.status());
        assertEquals(101, fourth.order().id());
        assertSame(riderB, fourth.rider());
        assertEquals(4L, fourth.travelTime());

        engine.completeDelivery(2);
        assertEquals(0, riderB.location());
        assertTrue(riderB.isAvailable());

        engine.completeDelivery(1);
        assertEquals(2, riderA.location());
        assertTrue(riderA.isAvailable());

        engine.submitOrder(103, 3, 4, 5L);
        AssignmentResult fifth = engine.assignNext();
        assertEquals(AssignmentStatus.ASSIGNED, fifth.status());
        assertEquals(103, fifth.order().id());
        assertSame(riderA, fifth.rider());
        assertEquals(2L, fifth.travelTime());
    }
}