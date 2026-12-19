package delivery;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class NodeMinHeapTest {
    @Test
    void emptyHeapHasZeroSizeIsValidAndThrowsOnPeekAndExtract() {
        NodeMinHeap heap = new NodeMinHeap();

        assertEquals(0, heap.size());
        assertTrue(heap.isEmpty());
        assertTrue(heap.isValidHeap());

        assertThrows(NoSuchElementException.class, () -> {
            heap.peekMinNode();
        });
        assertThrows(NoSuchElementException.class, () -> {
            heap.peekMinDist();
        });
        assertThrows(NoSuchElementException.class, () -> {
            heap.extractMinNode();
        });

        assertEquals(0, heap.size());
        assertTrue(heap.isEmpty());
        assertTrue(heap.isValidHeap());
    }

    @Test
    void singleInsertPeekDoesNotRemoveAndExtractEmptiesHeap() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(42, 77L);

        assertEquals(1, heap.size());
        assertFalse(heap.isEmpty());
        assertTrue(heap.isValidHeap());
        assertEquals(42, heap.peekMinNode());
        assertEquals(77L, heap.peekMinDist());
        assertEquals(42, heap.peekMinNode());
        assertEquals(77L, heap.peekMinDist());
        assertEquals(1, heap.size());
        assertTrue(heap.isValidHeap());

        assertEquals(42, heap.extractMinNode());

        assertEquals(0, heap.size());
        assertTrue(heap.isEmpty());
        assertTrue(heap.isValidHeap());
        assertThrows(NoSuchElementException.class, () -> {
            heap.peekMinNode();
        });
        assertThrows(NoSuchElementException.class, () -> {
            heap.peekMinDist();
        });
        assertThrows(NoSuchElementException.class, () -> {
            heap.extractMinNode();
        });
    }

    @Test
    void orderingBySmallestDistanceAscendingInsertion() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(10, 10L);
        heap.insert(11, 20L);
        heap.insert(12, 30L);
        heap.insert(13, 40L);

        assertExtractSequence(heap,
                new int[] {10, 11, 12, 13},
                new long[] {10L, 20L, 30L, 40L});
    }

    @Test
    void orderingBySmallestDistanceDescendingInsertion() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(13, 40L);
        heap.insert(12, 30L);
        heap.insert(11, 20L);
        heap.insert(10, 10L);

        assertExtractSequence(heap,
                new int[] {10, 11, 12, 13},
                new long[] {10L, 20L, 30L, 40L});
    }

    @Test
    void orderingBySmallestDistanceMixedInsertion() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(1, 30L);
        heap.insert(2, -10L);
        heap.insert(3, 0L);
        heap.insert(4, 20L);

        assertExtractSequence(heap,
                new int[] {2, 3, 4, 1},
                new long[] {-10L, 0L, 20L, 30L});
    }

    @Test
    void equalDistancesUseSmallerNodeId() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(30, 50L);
        heap.insert(10, 50L);
        heap.insert(20, 50L);

        assertExtractSequence(heap,
                new int[] {10, 20, 30},
                new long[] {50L, 50L, 50L});
    }

    @Test
    void distanceTiesAreInterleavedWithOtherDistances() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(50, 100L);
        heap.insert(1, 10L);
        heap.insert(30, 100L);
        heap.insert(2, 30L);
        heap.insert(20, 100L);

        assertExtractSequence(heap,
                new int[] {1, 2, 20, 30, 50},
                new long[] {10L, 30L, 100L, 100L, 100L});
    }

    @Test
    void extremeNodeIdsBreakDistanceTiesWithIntegerCompare() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(Integer.MAX_VALUE, 7L);
        heap.insert(-1, 7L);
        heap.insert(Integer.MIN_VALUE, 7L);
        heap.insert(0, 7L);
        heap.insert(1, 7L);

        assertExtractSequence(heap,
                new int[] {Integer.MIN_VALUE, -1, 0, 1, Integer.MAX_VALUE},
                new long[] {7L, 7L, 7L, 7L, 7L});
    }

    @Test
    void extremeLongDistancesUseLongCompareInsteadOfSubtraction() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(1, Long.MAX_VALUE);
        heap.insert(2, 0L);
        heap.insert(3, Long.MIN_VALUE);
        heap.insert(4, 1L);
        heap.insert(5, -1L);

        assertExtractSequence(heap,
                new int[] {3, 5, 2, 4, 1},
                new long[] {Long.MIN_VALUE, -1L, 0L, 1L, Long.MAX_VALUE});
    }

    @Test
    void duplicateNodeIdsAreAllKeptAndReturnedInPriorityOrder() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(7, 40L);
        heap.insert(7, 10L);
        heap.insert(7, 30L);
        heap.insert(7, 20L);
        heap.insert(5, 20L);

        assertEquals(5, heap.size());
        assertTrue(heap.isValidHeap());

        assertEquals(7, heap.peekMinNode());
        assertEquals(10L, heap.peekMinDist());

        assertExtractSequence(heap,
                new int[] {7, 5, 7, 7, 7},
                new long[] {10L, 20L, 20L, 30L, 40L});
    }

    @Test
    void growingPastInitialCapacityKeepsEntriesAlignedAndInExactOrder() {
        final int count = 150;
        int[] expectedNodes = new int[count];
        long[] expectedDistances = new long[count];
        NodeMinHeap heap = new NodeMinHeap();

        for (int i = 0; i < count; i++) {
            int node;
            long distance;
            if (i % 10 == 0) {
                node = 5;
                distance = ((long) (i % 7)) - 3L;
            } else if (i % 5 == 0) {
                node = i % 4;
                distance = 50L;
            } else {
                node = i - 75;
                distance = ((long) ((i * 37) % 41)) - 20L;
            }

            expectedNodes[i] = node;
            expectedDistances[i] = distance;
            heap.insert(node, distance);

            assertEquals(i + 1, heap.size());
            assertTrue(heap.isValidHeap(), "Heap invalid after insert at index " + i);
        }

        sortEntries(expectedNodes, expectedDistances);

        for (int i = 0; i < count; i++) {
            assertTrue(heap.isValidHeap(), "Heap invalid before extraction at index " + i);
            assertEquals(expectedDistances[i], heap.peekMinDist(), "Wrong min distance at index " + i);
            assertEquals(expectedNodes[i], heap.peekMinNode(), "Wrong min node at index " + i);
            assertEquals(expectedNodes[i], heap.extractMinNode(), "Wrong extracted node at index " + i);
            assertEquals(count - i - 1, heap.size());
            assertTrue(heap.isValidHeap(), "Heap invalid after extraction at index " + i);
        }

        assertTrue(heap.isEmpty());
    }

    @Test
    void isValidHeapRemainsTrueAfterMixedInsertAndExtractSequence() {
        NodeMinHeap heap = new NodeMinHeap();

        heap.insert(10, 10L);
        assertTrue(heap.isValidHeap());
        heap.insert(5, 5L);
        assertTrue(heap.isValidHeap());

        assertEquals(5L, heap.peekMinDist());
        assertEquals(5, heap.extractMinNode());
        assertTrue(heap.isValidHeap());

        heap.insert(5, 1L);
        assertTrue(heap.isValidHeap());
        heap.insert(2, 5L);
        assertTrue(heap.isValidHeap());
        heap.insert(20, 20L);
        assertTrue(heap.isValidHeap());

        assertEquals(5, heap.extractMinNode());
        assertTrue(heap.isValidHeap());

        heap.insert(0, 0L);
        assertTrue(heap.isValidHeap());

        assertEquals(0, heap.extractMinNode());
        assertTrue(heap.isValidHeap());
        assertEquals(2, heap.extractMinNode());
        assertTrue(heap.isValidHeap());
        assertEquals(10, heap.extractMinNode());
        assertTrue(heap.isValidHeap());
        assertEquals(20, heap.extractMinNode());
        assertTrue(heap.isValidHeap());
        assertTrue(heap.isEmpty());
    }

    private static void assertExtractSequence(NodeMinHeap heap, int[] expectedNodes, long[] expectedDistances) {
        assertEquals(expectedNodes.length, expectedDistances.length);
        for (int i = 0; i < expectedNodes.length; i++) {
            assertEquals(expectedDistances[i], heap.peekMinDist(), "Wrong min distance at index " + i);
            assertEquals(expectedNodes[i], heap.peekMinNode(), "Wrong min node at index " + i);
            assertEquals(expectedNodes[i], heap.extractMinNode(), "Wrong extracted node at index " + i);
            assertEquals(expectedNodes.length - i - 1, heap.size());
            assertTrue(heap.isValidHeap(), "Heap invalid after extraction at index " + i);
        }
        assertTrue(heap.isEmpty());
    }

    private static void sortEntries(int[] nodes, long[] distances) {
        for (int i = 0; i < nodes.length; i++) {
            int best = i;
            for (int j = i + 1; j < nodes.length; j++) {
                if (compareEntries(nodes[j], distances[j], nodes[best], distances[best]) < 0) {
                    best = j;
                }
            }
            int tempNode = nodes[i];
            nodes[i] = nodes[best];
            nodes[best] = tempNode;

            long tempDistance = distances[i];
            distances[i] = distances[best];
            distances[best] = tempDistance;
        }
    }

    private static int compareEntries(int leftNode, long leftDistance, int rightNode, long rightDistance) {
        int byDistance = Long.compare(leftDistance, rightDistance);
        if (byDistance != 0) {
            return byDistance;
        }
        return Integer.compare(leftNode, rightNode);
    }
}
