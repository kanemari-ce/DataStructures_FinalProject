package delivery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WeightedGraphTest {
    private static final int MISSING = -1;

    // O(1)
    @Test
    void constructorAcceptsZeroAndPositiveNodeCounts() {
        WeightedGraph empty = new WeightedGraph(0);
        assertEquals(0, empty.nodeCount());
        assertEquals(0, empty.edgeCount());

        WeightedGraph graph = new WeightedGraph(3);
        assertEquals(3, graph.nodeCount());
        assertEquals(0, graph.edgeCount());
        assertNull(graph.edgesFrom(0));
        assertNull(graph.edgesFrom(1));
        assertNull(graph.edgesFrom(2));

        assertThrows(IllegalArgumentException.class, () -> new WeightedGraph(-1));
    }

    // O(1) for this fixed-size graph
    @Test
    void directedEdgesAreIndependent() {
        WeightedGraph graph = new WeightedGraph(2);

        graph.addEdge(0, 1, 5);
        assertEquals(1, graph.edgeCount());
        assertEquals(5, edgeWeight(graph, 0, 1));
        assertEquals(MISSING, edgeWeight(graph, 1, 0));

        Edge forward = graph.edgesFrom(0);
        assertNotNull(forward);
        assertEquals(1, forward.to());
        assertEquals(5, forward.weight());
        assertNull(forward.next());
        assertNull(graph.edgesFrom(1));

        graph.addEdge(1, 0, 7);
        assertEquals(2, graph.edgeCount());
        assertEquals(5, edgeWeight(graph, 0, 1));
        assertEquals(7, edgeWeight(graph, 1, 0));

        Edge backward = graph.edgesFrom(1);
        assertNotNull(backward);
        assertEquals(0, backward.to());
        assertEquals(7, backward.weight());
        assertNull(backward.next());
    }

    // O(1) for this fixed-size graph
    @Test
    void zeroWeightEdgesAreAllowedOnAddAndUpdate() {
        WeightedGraph graph = new WeightedGraph(2);

        graph.addEdge(0, 1, 0);
        assertEquals(1, graph.edgeCount());
        assertEquals(0, edgeWeight(graph, 0, 1));

        graph.updateEdgeWeight(0, 1, 0);
        assertEquals(0, edgeWeight(graph, 0, 1));

        graph.updateEdgeWeight(0, 1, 9);
        assertEquals(9, edgeWeight(graph, 0, 1));

        graph.updateEdgeWeight(0, 1, 0);
        assertEquals(0, edgeWeight(graph, 0, 1));
        assertEquals(1, graph.edgeCount());
        assertEquals(1, chainLength(graph.edgesFrom(0)));
    }

    // O(1) for this fixed-size graph
    @Test
    void duplicateAddEdgeOverwritesWeightWithoutChangingEdgeCountOrChainLength() {
        WeightedGraph graph = new WeightedGraph(3);

        graph.addEdge(0, 1, 3);
        graph.addEdge(0, 2, 4);
        assertEquals(2, graph.edgeCount());

        graph.addEdge(0, 1, 9);
        assertEquals(2, graph.edgeCount());
        assertEquals(9, edgeWeight(graph, 0, 1));
        assertEquals(4, edgeWeight(graph, 0, 2));
        assertChainContainsTargets(graph, 0, new int[] {1, 2}, 2);
    }

    // O(1) for this fixed-size graph
    @Test
    void invalidOperationsThrowAndLeaveExistingEdgesUnchanged() {
        WeightedGraph graph = new WeightedGraph(3);
        graph.addEdge(0, 1, 2);
        graph.addEdge(1, 2, 3);
        graph.addEdge(2, 0, 4);
        assertThreeEdgeBaseline(graph);

        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(-1, 2, 5));
        assertThreeEdgeBaseline(graph);
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(3, 0, 5));
        assertThreeEdgeBaseline(graph);
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(0, -1, 5));
        assertThreeEdgeBaseline(graph);
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(0, 3, 5));
        assertThreeEdgeBaseline(graph);

        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(1, 1, 5));
        assertThreeEdgeBaseline(graph);

        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(0, 2, -1));
        assertThreeEdgeBaseline(graph);

        assertThrows(IllegalArgumentException.class, () -> graph.updateEdgeWeight(-1, 0, 5));
        assertThreeEdgeBaseline(graph);
        assertThrows(IllegalArgumentException.class, () -> graph.updateEdgeWeight(0, 3, 5));
        assertThreeEdgeBaseline(graph);
        assertThrows(IllegalArgumentException.class, () -> graph.updateEdgeWeight(2, 2, 5));
        assertThreeEdgeBaseline(graph);
        assertThrows(IllegalArgumentException.class, () -> graph.updateEdgeWeight(0, 1, -5));
        assertThreeEdgeBaseline(graph);

        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(-1, -1, -5));
        assertThreeEdgeBaseline(graph);
    }

    // O(1) for this fixed-size graph
    @Test
    void updateEdgeWeightThrowsForMissingEdgeAndRejectsNegativeWeight() {
        WeightedGraph graph = new WeightedGraph(2);
        graph.addEdge(0, 1, 6);

        assertThrows(IllegalArgumentException.class, () -> graph.updateEdgeWeight(1, 0, 5));
        assertEquals(6, edgeWeight(graph, 0, 1));
        assertEquals(1, graph.edgeCount());

        assertThrows(IllegalArgumentException.class, () -> graph.updateEdgeWeight(0, 1, -2));
        assertEquals(6, edgeWeight(graph, 0, 1));
        assertEquals(1, graph.edgeCount());
        assertEquals(1, chainLength(graph.edgesFrom(0)));
    }

    // O(1) for this fixed-size graph
    @Test
    void removeEdgeRemovesHeadMiddleAndTailWithoutBreakingOtherEdges() {
        WeightedGraph headGraph = newFanGraph();
        int[] headChain = chainTargets(headGraph, 0, 3);
        assertFanGraphHasTargets(headGraph, headChain, 3);
        assertTrue(headGraph.removeEdge(0, headChain[0]));
        assertEquals(MISSING, edgeWeight(headGraph, 0, headChain[0]));
        assertEquals(2, headGraph.edgeCount());
        assertFanGraphHasTargets(headGraph, new int[] {headChain[1], headChain[2]}, 2);

        WeightedGraph middleGraph = newFanGraph();
        int[] middleChain = chainTargets(middleGraph, 0, 3);
        assertFanGraphHasTargets(middleGraph, middleChain, 3);
        assertTrue(middleGraph.removeEdge(0, middleChain[1]));
        assertEquals(MISSING, edgeWeight(middleGraph, 0, middleChain[1]));
        assertEquals(2, middleGraph.edgeCount());
        assertFanGraphHasTargets(middleGraph, new int[] {middleChain[0], middleChain[2]}, 2);

        WeightedGraph tailGraph = newFanGraph();
        int[] tailChain = chainTargets(tailGraph, 0, 3);
        assertFanGraphHasTargets(tailGraph, tailChain, 3);

        Edge first = tailGraph.edgesFrom(0);
        assertNotNull(first);
        assertEquals(tailChain[0], first.to());
        Edge second = first.next();
        assertNotNull(second);
        assertEquals(tailChain[1], second.to());
        assertNotEquals(first.to(), second.to());
        Edge third = second.next();
        assertNotNull(third);
        assertEquals(tailChain[2], third.to());
        assertNull(third.next());

        assertTrue(tailGraph.removeEdge(0, tailChain[2]));
        assertEquals(MISSING, edgeWeight(tailGraph, 0, tailChain[2]));
        assertEquals(2, tailGraph.edgeCount());
        assertFanGraphHasTargets(tailGraph, new int[] {tailChain[0], tailChain[1]}, 2);
    }

    // O(1) for this fixed-size graph
    @Test
    void removeEdgeLeavesOppositeDirectionUntouched() {
        WeightedGraph graph = new WeightedGraph(2);
        graph.addEdge(0, 1, 4);
        graph.addEdge(1, 0, 9);

        assertTrue(graph.removeEdge(0, 1));
        assertEquals(MISSING, edgeWeight(graph, 0, 1));
        assertEquals(9, edgeWeight(graph, 1, 0));
        assertEquals(1, graph.edgeCount());
        assertNull(graph.edgesFrom(0));
        assertNotNull(graph.edgesFrom(1));
    }

    // O(1) for this fixed-size graph
    @Test
    void removeEdgeReturnValuesAndInvalidIds() {
        WeightedGraph graph = new WeightedGraph(3);
        graph.addEdge(0, 1, 5);

        assertFalse(graph.removeEdge(1, 2));
        assertEquals(5, edgeWeight(graph, 0, 1));
        assertEquals(1, graph.edgeCount());

        assertTrue(graph.removeEdge(0, 1));
        assertFalse(graph.removeEdge(0, 1));
        assertEquals(0, graph.edgeCount());

        assertThrows(IllegalArgumentException.class, () -> graph.removeEdge(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> graph.removeEdge(0, 3));
        assertThrows(IllegalArgumentException.class, () -> graph.removeEdge(2, 2));
        assertEquals(0, graph.edgeCount());
    }

    // O(1)
    @Test
    void edgesFromThrowsForInvalidNodeIdsIncludingEmptyGraph() {
        WeightedGraph empty = new WeightedGraph(0);
        assertThrows(IllegalArgumentException.class, () -> empty.edgesFrom(0));

        WeightedGraph graph = new WeightedGraph(3);
        assertThrows(IllegalArgumentException.class, () -> graph.edgesFrom(-1));
        assertThrows(IllegalArgumentException.class, () -> graph.edgesFrom(3));
        assertNull(graph.edgesFrom(0));
        assertNull(graph.edgesFrom(1));
        assertNull(graph.edgesFrom(2));
    }

    // O(1) for this fixed-size graph
    @Test
    void reversedFlipsEveryDirectedEdgeWithExactWeightIncludingZero() {
        WeightedGraph graph = new WeightedGraph(4);
        graph.addEdge(0, 1, 7);
        graph.addEdge(1, 2, 0);
        graph.addEdge(3, 0, 5);
        graph.addEdge(0, 3, 2);

        WeightedGraph reversed = graph.reversed();

        assertEquals(4, reversed.nodeCount());
        assertEquals(4, reversed.edgeCount());
        assertEquals(7, edgeWeight(reversed, 1, 0));
        assertEquals(0, edgeWeight(reversed, 2, 1));
        assertEquals(5, edgeWeight(reversed, 0, 3));
        assertEquals(2, edgeWeight(reversed, 3, 0));
        assertEquals(MISSING, edgeWeight(reversed, 0, 1));
        assertEquals(MISSING, edgeWeight(reversed, 1, 2));

        assertEquals(7, edgeWeight(graph, 0, 1));
        assertEquals(0, edgeWeight(graph, 1, 2));
        assertEquals(5, edgeWeight(graph, 3, 0));
        assertEquals(2, edgeWeight(graph, 0, 3));

        Edge reversedEdge = reversed.edgesFrom(1);
        assertNotNull(reversedEdge);
        assertEquals(0, reversedEdge.to());
        assertEquals(7, reversedEdge.weight());
        assertNull(reversedEdge.next());
    }

    // O(V)
    @Test
    void reversedHandlesEmptyGraph() {
        WeightedGraph empty = new WeightedGraph(0);
        WeightedGraph reversedEmpty = empty.reversed();
        assertEquals(0, reversedEmpty.nodeCount());
        assertEquals(0, reversedEmpty.edgeCount());

        WeightedGraph noEdges = new WeightedGraph(3);
        WeightedGraph reversedNoEdges = noEdges.reversed();
        assertEquals(3, reversedNoEdges.nodeCount());
        assertEquals(0, reversedNoEdges.edgeCount());
        for (int node = 0; node < reversedNoEdges.nodeCount(); node++) {
            assertNull(reversedNoEdges.edgesFrom(node));
        }
    }

    // O(1) for this fixed-size graph
    @Test
    void reversedIsIndependentFromLaterOriginalChanges() {
        WeightedGraph original = new WeightedGraph(4);
        original.addEdge(0, 1, 4);
        original.addEdge(1, 2, 6);

        WeightedGraph reversed = original.reversed();
        assertEquals(2, reversed.edgeCount());
        assertEquals(4, edgeWeight(reversed, 1, 0));
        assertEquals(6, edgeWeight(reversed, 2, 1));

        original.updateEdgeWeight(0, 1, 99);
        original.removeEdge(1, 2);
        original.addEdge(2, 3, 8);

        assertEquals(2, reversed.edgeCount());
        assertEquals(4, edgeWeight(reversed, 1, 0));
        assertEquals(6, edgeWeight(reversed, 2, 1));
        assertEquals(MISSING, edgeWeight(reversed, 3, 2));
    }

    // O(outDegree(from))
    private static int edgeWeight(WeightedGraph graph, int from, int to) {
        Edge edge = graph.edgesFrom(from);
        while (edge != null) {
            if (edge.to() == to) {
                return edge.weight();
            }
            edge = edge.next();
        }
        return MISSING;
    }

    // O(outDegree(from))
    private static int chainLength(Edge head) {
        int length = 0;
        Edge edge = head;
        while (edge != null) {
            length++;
            edge = edge.next();
        }
        return length;
    }

    // O(outDegree(from))
    private static int[] chainTargets(WeightedGraph graph, int from, int max) {
        int[] targets = new int[max];
        for (int i = 0; i < max; i++) {
            targets[i] = MISSING;
        }

        int count = 0;
        Edge edge = graph.edgesFrom(from);
        while (edge != null) {
            assertTrue(count < max, "Adjacency chain is longer than the test expects.");
            targets[count] = edge.to();
            count++;
            edge = edge.next();
        }
        return targets;
    }

    // O(outDegree(from) + expectedCount)
    private static void assertChainContainsTargets(
            WeightedGraph graph, int from, int[] expectedTargets, int expectedCount) {
        assertEquals(expectedCount, chainLength(graph.edgesFrom(from)));
        for (int i = 0; i < expectedCount; i++) {
            assertNotEquals(MISSING, edgeWeight(graph, from, expectedTargets[i]));
        }
    }

    // O(1)
    private static int fanWeight(int target) {
        if (target == 1) {
            return 11;
        }
        if (target == 2) {
            return 22;
        }
        if (target == 3) {
            return 33;
        }
        return MISSING;
    }

    // O(1) for this fixed-size graph
    private static WeightedGraph newFanGraph() {
        WeightedGraph graph = new WeightedGraph(4);
        graph.addEdge(0, 1, 11);
        graph.addEdge(0, 2, 22);
        graph.addEdge(0, 3, 33);
        return graph;
    }

    // O(outDegree(0))
    private static void assertFanGraphHasTargets(WeightedGraph graph, int[] targets, int count) {
        assertEquals(count, chainLength(graph.edgesFrom(0)));
        for (int i = 0; i < count; i++) {
            assertEquals(fanWeight(targets[i]), edgeWeight(graph, 0, targets[i]));
        }
    }

    // O(1) for this fixed-size graph
    private static void assertThreeEdgeBaseline(WeightedGraph graph) {
        assertEquals(3, graph.edgeCount());
        assertEquals(2, edgeWeight(graph, 0, 1));
        assertEquals(3, edgeWeight(graph, 1, 2));
        assertEquals(4, edgeWeight(graph, 2, 0));
        assertEquals(MISSING, edgeWeight(graph, 1, 0));
        assertEquals(1, chainLength(graph.edgesFrom(0)));
        assertEquals(1, chainLength(graph.edgesFrom(1)));
        assertEquals(1, chainLength(graph.edgesFrom(2)));
    }
}
