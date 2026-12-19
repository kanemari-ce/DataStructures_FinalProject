package delivery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DijkstraTest {

    @Test
    void invalidInputsThrowIllegalArgumentException() {
        WeightedGraph graph = new WeightedGraph(3);
        graph.addEdge(0, 1, 1);

        assertThrows(IllegalArgumentException.class, () -> Dijkstra.shortestPathsHeap(null, 0));
        assertThrows(IllegalArgumentException.class, () -> Dijkstra.shortestPathsArrayScan(null, 0));

        assertThrows(IllegalArgumentException.class, () -> Dijkstra.shortestPathsHeap(graph, -1));
        assertThrows(IllegalArgumentException.class, () -> Dijkstra.shortestPathsArrayScan(graph, -1));

        assertThrows(IllegalArgumentException.class, () -> Dijkstra.shortestPathsHeap(graph, 3));
        assertThrows(IllegalArgumentException.class, () -> Dijkstra.shortestPathsArrayScan(graph, 3));

        WeightedGraph empty = new WeightedGraph(0);
        assertThrows(IllegalArgumentException.class, () -> Dijkstra.shortestPathsHeap(empty, 0));
        assertThrows(IllegalArgumentException.class, () -> Dijkstra.shortestPathsArrayScan(empty, 0));
    }

    @Test
    void singleNodeGraph() {
        WeightedGraph graph = new WeightedGraph(1);

        DijkstraResult heap = Dijkstra.shortestPathsHeap(graph, 0);
        DijkstraResult scan = Dijkstra.shortestPathsArrayScan(graph, 0);

        assertSingleNodeResult(heap);
        assertSingleNodeResult(scan);
        assertResultsAgree(graph, 0, heap, scan);
    }

    @Test
    void multiHopShortestPathBeatsDirectHeavyEdgeAndGraphIsDirected() {
        WeightedGraph graph = new WeightedGraph(4);
        graph.addEdge(0, 1, 1);
        graph.addEdge(1, 2, 2);
        graph.addEdge(2, 3, 3);
        graph.addEdge(0, 3, 100);

        DijkstraResult heap = Dijkstra.shortestPathsHeap(graph, 0);
        DijkstraResult scan = Dijkstra.shortestPathsArrayScan(graph, 0);

        assertResult(heap, 0, 4, new boolean[] {true, true, true, true},
                new long[] {0L, 1L, 3L, 6L},
                new int[] {-1, 0, 1, 2},
                new int[][] {{0}, {0, 1}, {0, 1, 2}, {0, 1, 2, 3}});
        assertResult(scan, 0, 4, new boolean[] {true, true, true, true},
                new long[] {0L, 1L, 3L, 6L},
                new int[] {-1, 0, 1, 2},
                new int[][] {{0}, {0, 1}, {0, 1, 2}, {0, 1, 2, 3}});

        DijkstraResult reverse = Dijkstra.shortestPathsHeap(graph, 1);
        DijkstraResult reverseScan = Dijkstra.shortestPathsArrayScan(graph, 1);
        assertTrue(reverse.reachable(3));
        assertFalse(reverse.reachable(0));
        assertEquals(-1, reverse.previousOf(0));
        assertThrows(NoRouteException.class, () -> reverse.distanceTo(0));
        assertThrows(NoRouteException.class, () -> reverse.pathTo(0));
        assertResultsAgree(graph, 1, reverse, reverseScan);
    }

    @Test
    void zeroWeightEdgesAndZeroWeightCyclesTerminateCleanly() {
        WeightedGraph graph = new WeightedGraph(4);
        graph.addEdge(0, 1, 0);
        graph.addEdge(1, 2, 0);
        graph.addEdge(2, 1, 0);
        graph.addEdge(2, 3, 0);
        graph.addEdge(0, 3, 5);

        DijkstraResult heap = Dijkstra.shortestPathsHeap(graph, 0);
        DijkstraResult scan = Dijkstra.shortestPathsArrayScan(graph, 0);

        assertEquals(0L, heap.distanceTo(0));
        assertEquals(0L, heap.distanceTo(1));
        assertEquals(0L, heap.distanceTo(2));
        assertEquals(0L, heap.distanceTo(3));
        assertArrayEquals(new int[] {0}, heap.pathTo(0));
        assertArrayEquals(new int[] {0, 1, 2, 3}, heap.pathTo(3));
        assertResultsAgree(graph, 0, heap, scan);
    }

    @Test
    void disconnectedAndUnreachableNodesBehaveCorrectly() {
        WeightedGraph graph = new WeightedGraph(4);
        graph.addEdge(0, 1, 5);
        graph.addEdge(2, 3, 1);

        DijkstraResult heap = Dijkstra.shortestPathsHeap(graph, 0);
        DijkstraResult scan = Dijkstra.shortestPathsArrayScan(graph, 0);

        for (int i = 0; i < 2; i++) {
            DijkstraResult result = i == 0 ? heap : scan;
            assertTrue(result.reachable(0));
            assertTrue(result.reachable(1));
            assertFalse(result.reachable(2));
            assertFalse(result.reachable(3));
            assertEquals(-1, result.previousOf(2));
            assertEquals(-1, result.previousOf(3));
            assertThrows(NoRouteException.class, () -> result.distanceTo(2));
            assertThrows(NoRouteException.class, () -> result.distanceTo(3));
            assertThrows(NoRouteException.class, () -> result.pathTo(2));
            assertThrows(NoRouteException.class, () -> result.pathTo(3));

            assertThrows(IllegalArgumentException.class, () -> result.reachable(-1));
            assertThrows(IllegalArgumentException.class, () -> result.reachable(4));
            assertThrows(IllegalArgumentException.class, () -> result.distanceTo(-1));
            assertThrows(IllegalArgumentException.class, () -> result.distanceTo(4));
            assertThrows(IllegalArgumentException.class, () -> result.previousOf(-1));
            assertThrows(IllegalArgumentException.class, () -> result.previousOf(4));
            assertThrows(IllegalArgumentException.class, () -> result.pathTo(-1));
            assertThrows(IllegalArgumentException.class, () -> result.pathTo(4));
        }

        assertResultsAgree(graph, 0, heap, scan);
    }

    @Test
    void lazyHeapSkipsStaleEntriesAfterMultipleRelaxations() {
        WeightedGraph graph = new WeightedGraph(5);
        graph.addEdge(0, 4, 30);
        graph.addEdge(0, 1, 1);
        graph.addEdge(0, 2, 1);
        graph.addEdge(1, 4, 19);
        graph.addEdge(2, 4, 9);
        graph.addEdge(0, 3, 5);
        graph.addEdge(3, 4, 100);

        DijkstraResult heap = Dijkstra.shortestPathsHeap(graph, 0);
        DijkstraResult scan = Dijkstra.shortestPathsArrayScan(graph, 0);

        assertEquals(0L, heap.distanceTo(0));
        assertEquals(1L, heap.distanceTo(1));
        assertEquals(1L, heap.distanceTo(2));
        assertEquals(5L, heap.distanceTo(3));
        assertEquals(10L, heap.distanceTo(4));
        assertArrayEquals(new int[] {0, 2, 4}, heap.pathTo(4));
        assertEquals(2, heap.previousOf(4));

        assertResultsAgree(graph, 0, heap, scan);
    }

    @Test
    void largeWeightsDoNotOverflowAndUnreachableMaxValueDoesNotBecomeNegative() {
        WeightedGraph graph = new WeightedGraph(5);
        graph.addEdge(0, 1, Integer.MAX_VALUE);
        graph.addEdge(1, 2, Integer.MAX_VALUE);
        graph.addEdge(2, 3, Integer.MAX_VALUE);
        graph.addEdge(4, 3, 5);

        DijkstraResult heap = Dijkstra.shortestPathsHeap(graph, 0);
        DijkstraResult scan = Dijkstra.shortestPathsArrayScan(graph, 0);

        long expected = (long) Integer.MAX_VALUE + (long) Integer.MAX_VALUE + (long) Integer.MAX_VALUE;
        assertEquals((long) Integer.MAX_VALUE, heap.distanceTo(1));
        assertEquals((long) Integer.MAX_VALUE + (long) Integer.MAX_VALUE, heap.distanceTo(2));
        assertEquals(expected, heap.distanceTo(3));
        assertFalse(heap.reachable(4));
        assertEquals(-1, heap.previousOf(4));
        assertThrows(NoRouteException.class, () -> heap.distanceTo(4));
        assertThrows(NoRouteException.class, () -> heap.pathTo(4));
        assertArrayEquals(new int[] {0, 1, 2, 3}, heap.pathTo(3));

        assertResultsAgree(graph, 0, heap, scan);
    }

    @Test
    void multipleGraphsAgreeIncludingTieCases() {
        WeightedGraph tie = new WeightedGraph(4);
        tie.addEdge(0, 1, 1);
        tie.addEdge(1, 3, 1);
        tie.addEdge(0, 2, 1);
        tie.addEdge(2, 3, 1);

        DijkstraResult tieHeap = Dijkstra.shortestPathsHeap(tie, 0);
        DijkstraResult tieScan = Dijkstra.shortestPathsArrayScan(tie, 0);
        assertEquals(2L, tieHeap.distanceTo(3));
        assertEquals(2L, tieScan.distanceTo(3));
        assertValidPath(tie, tieHeap, 3, 2L);
        assertValidPath(tie, tieScan, 3, 2L);
        assertResultsAgreeOnReachabilityAndDistance(tie, 0, tieHeap, tieScan);

        WeightedGraph mixed = new WeightedGraph(6);
        mixed.addEdge(0, 1, 2);
        mixed.addEdge(0, 2, 5);
        mixed.addEdge(1, 2, 1);
        mixed.addEdge(1, 3, 2);
        mixed.addEdge(2, 3, 1);
        mixed.addEdge(3, 4, 1);
        mixed.addEdge(1, 4, 5);
        mixed.addEdge(4, 5, 3);
        mixed.addEdge(0, 5, 10);

        DijkstraResult mixedHeap = Dijkstra.shortestPathsHeap(mixed, 0);
        DijkstraResult mixedScan = Dijkstra.shortestPathsArrayScan(mixed, 0);
        assertResultsAgree(mixed, 0, mixedHeap, mixedScan);

        WeightedGraph dense = new WeightedGraph(5);
        dense.addEdge(0, 1, 1);
        dense.addEdge(0, 2, 5);
        dense.addEdge(0, 3, 10);
        dense.addEdge(1, 2, 2);
        dense.addEdge(2, 3, 1);
        dense.addEdge(1, 3, 10);
        dense.addEdge(3, 4, 2);
        dense.addEdge(2, 4, 10);

        DijkstraResult denseHeap = Dijkstra.shortestPathsHeap(dense, 0);
        DijkstraResult denseScan = Dijkstra.shortestPathsArrayScan(dense, 0);
        assertResultsAgree(dense, 0, denseHeap, denseScan);

        for (int source = 0; source < dense.nodeCount(); source++) {
            assertResultsAgree(dense, source,
                    Dijkstra.shortestPathsHeap(dense, source),
                    Dijkstra.shortestPathsArrayScan(dense, source));
        }
    }

    private static void assertSingleNodeResult(DijkstraResult result) {
        assertEquals(0, result.source());
        assertEquals(1, result.nodeCount());
        assertTrue(result.reachable(0));
        assertEquals(0L, result.distanceTo(0));
        assertEquals(-1, result.previousOf(0));
        assertArrayEquals(new int[] {0}, result.pathTo(0));
    }

    private static void assertResult(
            DijkstraResult result,
            int expectedSource,
            int expectedNodeCount,
            boolean[] reachable,
            long[] distances,
            int[] previous,
            int[][] paths) {
        assertEquals(expectedSource, result.source());
        assertEquals(expectedNodeCount, result.nodeCount());
        for (int node = 0; node < expectedNodeCount; node++) {
            final int target = node;
            assertEquals(reachable[target], result.reachable(target), "reachability mismatch at node " + target);
            assertEquals(previous[target], result.previousOf(target), "previous mismatch at node " + target);
            if (reachable[target]) {
                assertEquals(distances[target], result.distanceTo(target), "distance mismatch at node " + target);
                assertArrayEquals(paths[target], result.pathTo(target), "path mismatch at node " + target);
            } else {
                assertThrows(NoRouteException.class, () -> result.distanceTo(target));
                assertThrows(NoRouteException.class, () -> result.pathTo(target));
            }
        }
    }

    private static void assertResultsAgree(WeightedGraph graph, int source, DijkstraResult heap, DijkstraResult scan) {
        assertEquals(source, heap.source());
        assertEquals(source, scan.source());
        assertEquals(graph.nodeCount(), heap.nodeCount());
        assertEquals(graph.nodeCount(), scan.nodeCount());

        for (int node = 0; node < graph.nodeCount(); node++) {
            final int target = node;
            assertEquals(heap.reachable(target), scan.reachable(target), "reachability differs at node " + target);
            assertEquals(heap.previousOf(target), scan.previousOf(target), "previous differs at node " + target);
            if (heap.reachable(target)) {
                assertEquals(heap.distanceTo(target), scan.distanceTo(target), "distance differs at node " + target);
                assertArrayEquals(heap.pathTo(target), scan.pathTo(target), "path differs at node " + target);
                assertValidPath(graph, heap, target, heap.distanceTo(target));
                assertValidPath(graph, scan, target, scan.distanceTo(target));
            } else {
                assertThrows(NoRouteException.class, () -> heap.distanceTo(target));
                assertThrows(NoRouteException.class, () -> heap.pathTo(target));
                assertThrows(NoRouteException.class, () -> scan.distanceTo(target));
                assertThrows(NoRouteException.class, () -> scan.pathTo(target));
            }
        }
    }

    private static void assertResultsAgreeOnReachabilityAndDistance(
            WeightedGraph graph, int source, DijkstraResult heap, DijkstraResult scan) {
        assertEquals(source, heap.source());
        assertEquals(source, scan.source());
        assertEquals(graph.nodeCount(), heap.nodeCount());
        assertEquals(graph.nodeCount(), scan.nodeCount());

        for (int node = 0; node < graph.nodeCount(); node++) {
            final int target = node;
            assertEquals(heap.reachable(target), scan.reachable(target), "reachability differs at node " + target);
            if (heap.reachable(target)) {
                assertEquals(heap.distanceTo(target), scan.distanceTo(target), "distance differs at node " + target);
                assertValidPath(graph, heap, target, heap.distanceTo(target));
                assertValidPath(graph, scan, target, scan.distanceTo(target));
            } else {
                assertEquals(-1, heap.previousOf(target));
                assertEquals(-1, scan.previousOf(target));
                assertThrows(NoRouteException.class, () -> heap.distanceTo(target));
                assertThrows(NoRouteException.class, () -> heap.pathTo(target));
                assertThrows(NoRouteException.class, () -> scan.distanceTo(target));
                assertThrows(NoRouteException.class, () -> scan.pathTo(target));
            }
        }
    }

    private static void assertValidPath(WeightedGraph graph, DijkstraResult result, int target, long expectedDistance) {
        int[] path = result.pathTo(target);
        assertNotNull(path);
        assertTrue(path.length > 0);
        assertEquals(result.source(), path[0], "path must start at source");
        assertEquals(target, path[path.length - 1], "path must end at target");

        long total = 0L;
        for (int i = 0; i < path.length - 1; i++) {
            int from = path[i];
            int to = path[i + 1];
            int weight = edgeWeight(graph, from, to);
            assertTrue(weight >= 0, "path uses missing edge " + from + " -> " + to);
            total += weight;
        }
        assertEquals(expectedDistance, total, "path total does not match distanceTo");

        if (target == result.source()) {
            assertEquals(-1, result.previousOf(target));
        } else {
            assertEquals(path[path.length - 2], result.previousOf(target), "previousOf must match path predecessor");
        }
    }

    private static int edgeWeight(WeightedGraph graph, int from, int to) {
        Edge edge = graph.edgesFrom(from);
        while (edge != null) {
            if (edge.to() == to) {
                return edge.weight();
            }
            edge = edge.next();
        }
        return -1;
    }
}

