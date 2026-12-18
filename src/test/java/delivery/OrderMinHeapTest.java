package delivery;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class OrderMinHeapTest {
    @Test
    void orderConstructorExposesAllFields() {
        Order order = new Order(7, 2, 3, 123L, 456L);

        assertEquals(7, order.id());
        assertEquals(2, order.pickupNode());
        assertEquals(3, order.dropOffNode());
        assertEquals(123L, order.deadline());
        assertEquals(456L, order.arrivalOrder());
    }

    @Test
    void emptyHeapHasZeroSizeIsValidAndThrowsOnPeekAndExtract() {
        OrderMinHeap heap = new OrderMinHeap();

        assertEquals(0, heap.size());
        assertTrue(heap.isEmpty());
        assertTrue(heap.isValidHeap());
        assertThrows(NoSuchElementException.class, () -> {
            heap.peekMin();
        });
        assertThrows(NoSuchElementException.class, () -> {
            heap.extractMin();
        });
        assertEquals(0, heap.size());
        assertTrue(heap.isEmpty());
        assertTrue(heap.isValidHeap());
    }

    @Test
    void singleInsertPeekDoesNotRemoveAndExtractEmptiesHeap() {
        OrderMinHeap heap = new OrderMinHeap();
        Order order = order(1, 100L, 7L);

        heap.insert(order);

        assertEquals(1, heap.size());
        assertFalse(heap.isEmpty());
        assertTrue(heap.isValidHeap());
        assertSame(order, heap.peekMin());
        assertSame(order, heap.peekMin());
        assertEquals(1, heap.size());
        assertFalse(heap.isEmpty());
        assertTrue(heap.isValidHeap());

        assertSame(order, heap.extractMin());

        assertEquals(0, heap.size());
        assertTrue(heap.isEmpty());
        assertTrue(heap.isValidHeap());
        assertThrows(NoSuchElementException.class, () -> {
            heap.peekMin();
        });
        assertThrows(NoSuchElementException.class, () -> {
            heap.extractMin();
        });
    }

    @Test
    void ascendingDeadlineInsertionExtractsEarliestDeadlineFirst() {
        OrderMinHeap heap = new OrderMinHeap();
        Order first = order(1, 100L, 400L);
        Order second = order(2, 200L, 300L);
        Order third = order(3, 300L, 200L);
        Order fourth = order(4, 400L, 100L);

        heap.insert(first);
        heap.insert(second);
        heap.insert(third);
        heap.insert(fourth);

        assertExtractSequence(heap, first, second, third, fourth);
    }

    @Test
    void descendingDeadlineInsertionExtractsEarliestDeadlineFirst() {
        OrderMinHeap heap = new OrderMinHeap();
        Order first = order(1, 100L, 400L);
        Order second = order(2, 200L, 300L);
        Order third = order(3, 300L, 200L);
        Order fourth = order(4, 400L, 100L);

        heap.insert(fourth);
        heap.insert(third);
        heap.insert(second);
        heap.insert(first);

        assertExtractSequence(heap, first, second, third, fourth);
    }

    @Test
    void mixedDeadlineInsertionExtractsEarliestDeadlineFirst() {
        OrderMinHeap heap = new OrderMinHeap();
        Order first = order(1, 30L, 100L);
        Order second = order(2, -10L, 200L);
        Order third = order(3, 0L, 300L);
        Order fourth = order(4, 20L, 400L);

        heap.insert(first);
        heap.insert(second);
        heap.insert(third);
        heap.insert(fourth);

        assertExtractSequence(heap, second, third, fourth, first);
    }

    @Test
    void equalDeadlinesUseSmallerArrivalOrder() {
        OrderMinHeap heap = new OrderMinHeap();
        Order latestArrival = order(1, 50L, 30L);
        Order earliestArrival = order(2, 50L, 10L);
        Order middleArrival = order(3, 50L, 20L);

        heap.insert(latestArrival);
        heap.insert(earliestArrival);
        heap.insert(middleArrival);

        assertExtractSequence(heap, earliestArrival, middleArrival, latestArrival);
    }

    @Test
    void equalDeadlineTiesAreInterleavedWithOtherDeadlines() {
        OrderMinHeap heap = new OrderMinHeap();
        Order lateTieA = order(1, 50L, 20L);
        Order early = order(2, 10L, 100L);
        Order lateTieB = order(3, 50L, 5L);
        Order middle = order(4, 30L, 1L);
        Order lateTieC = order(5, 50L, 50L);

        heap.insert(lateTieA);
        heap.insert(early);
        heap.insert(lateTieB);
        heap.insert(middle);
        heap.insert(lateTieC);

        assertExtractSequence(heap, early, middle, lateTieB, lateTieA, lateTieC);
    }

    @Test
    void extremeDeadlineValuesUseLongCompareInsteadOfSubtraction() {
        OrderMinHeap heap = new OrderMinHeap();
        Order minimum = order(1, Long.MIN_VALUE, 0L);
        Order negative = order(2, -1L, 0L);
        Order zero = order(3, 0L, 0L);
        Order positive = order(4, 1L, 0L);
        Order maximum = order(5, Long.MAX_VALUE, 0L);

        heap.insert(maximum);
        heap.insert(zero);
        heap.insert(minimum);
        heap.insert(positive);
        heap.insert(negative);

        assertExtractSequence(heap, minimum, negative, zero, positive, maximum);
    }

    @Test
    void extremeArrivalOrderValuesBreakEqualDeadlineTiesWithLongCompare() {
        OrderMinHeap heap = new OrderMinHeap();
        Order maximum = order(1, 7L, Long.MAX_VALUE);
        Order negative = order(2, 7L, -1L);
        Order minimum = order(3, 7L, Long.MIN_VALUE);
        Order zero = order(4, 7L, 0L);
        Order positive = order(5, 7L, 1L);

        heap.insert(maximum);
        heap.insert(positive);
        heap.insert(minimum);
        heap.insert(zero);
        heap.insert(negative);

        assertExtractSequence(heap, minimum, negative, zero, positive, maximum);
    }

    @Test
    void growingPastInitialCapacityPreservesAllEntriesAndSortedExtractionOrder() {
        final int count = 150;
        Order[] orders = new Order[count];
        OrderMinHeap heap = new OrderMinHeap();

        for (int i = 0; i < count; i++) {
            long deadline = ((long) (i * 37) % count) - (count / 2);
            long arrivalOrder = (long) (i * 53) % count;
            orders[i] = new Order(i + 1, i % 5, (i + 1) % 5, deadline, arrivalOrder);
            heap.insert(orders[i]);
            assertEquals(i + 1, heap.size());
            assertTrue(heap.isValidHeap(), "Heap invalid after insert at index " + i);
        }

        Order[] expected = sortedCopy(orders);
        assertEquals(count, heap.size());

        for (int i = 0; i < count; i++) {
            assertSame(expected[i], heap.extractMin(), "Wrong order extracted at index " + i);
            assertEquals(count - i - 1, heap.size());
            assertTrue(heap.isValidHeap(), "Heap invalid after extraction at index " + i);
        }

        assertTrue(heap.isEmpty());
    }

    @Test
    void isValidHeapRemainsTrueAfterMixedInsertAndExtractSequence() {
        OrderMinHeap heap = new OrderMinHeap();
        Order a = order(1, 10L, 1L);
        Order b = order(2, 5L, 2L);

        heap.insert(a);
        assertTrue(heap.isValidHeap());
        heap.insert(b);
        assertTrue(heap.isValidHeap());

        assertSame(b, heap.extractMin());
        assertTrue(heap.isValidHeap());

        Order c = order(3, 5L, 1L);
        Order d = order(4, 20L, 0L);
        heap.insert(c);
        assertTrue(heap.isValidHeap());
        heap.insert(d);
        assertTrue(heap.isValidHeap());

        assertSame(c, heap.extractMin());
        assertTrue(heap.isValidHeap());

        Order e = order(5, 0L, 9L);
        heap.insert(e);
        assertTrue(heap.isValidHeap());

        assertSame(e, heap.extractMin());
        assertTrue(heap.isValidHeap());
        assertSame(a, heap.extractMin());
        assertTrue(heap.isValidHeap());
        assertSame(d, heap.extractMin());
        assertTrue(heap.isValidHeap());
        assertTrue(heap.isEmpty());
    }

    @Test
    void insertNullThrowsIllegalArgumentExceptionWithoutChangingHeap() {
        OrderMinHeap heap = new OrderMinHeap();
        Order first = order(1, 10L, 1L);
        Order second = order(2, 20L, 2L);
        heap.insert(first);
        heap.insert(second);
        assertTrue(heap.isValidHeap());

        assertThrows(IllegalArgumentException.class, () -> {
            heap.insert(null);
        });

        assertEquals(2, heap.size());
        assertFalse(heap.isEmpty());
        assertTrue(heap.isValidHeap());
        assertSame(first, heap.peekMin());
        assertSame(first, heap.extractMin());
        assertSame(second, heap.extractMin());
        assertTrue(heap.isEmpty());

        assertThrows(IllegalArgumentException.class, () -> {
            heap.insert(null);
        });

        assertEquals(0, heap.size());
        assertTrue(heap.isEmpty());
        assertTrue(heap.isValidHeap());
    }

    private static Order order(int id, long deadline, long arrivalOrder) {
        return new Order(id, id % 5, (id + 1) % 5, deadline, arrivalOrder);
    }

    private static void assertExtractSequence(OrderMinHeap heap, Order... expected) {
        for (int i = 0; i < expected.length; i++) {
            assertSame(expected[i], heap.extractMin(), "Wrong order extracted at index " + i);
            assertEquals(expected.length - i - 1, heap.size());
            assertTrue(heap.isValidHeap(), "Heap invalid after extraction at index " + i);
        }
        assertTrue(heap.isEmpty());
    }

    private static Order[] sortedCopy(Order[] source) {
        Order[] sorted = new Order[source.length];
        for (int i = 0; i < source.length; i++) {
            sorted[i] = source[i];
        }

        for (int i = 0; i < sorted.length; i++) {
            int best = i;
            for (int j = i + 1; j < sorted.length; j++) {
                if (compareOrders(sorted[j], sorted[best]) < 0) {
                    best = j;
                }
            }
            Order temp = sorted[i];
            sorted[i] = sorted[best];
            sorted[best] = temp;
        }
        return sorted;
    }

    private static int compareOrders(Order left, Order right) {
        int byDeadline = Long.compare(left.deadline(), right.deadline());
        if (byDeadline != 0) {
            return byDeadline;
        }
        int byArrivalOrder = Long.compare(left.arrivalOrder(), right.arrivalOrder());
        if (byArrivalOrder != 0) {
            return byArrivalOrder;
        }
        return Integer.compare(left.id(), right.id());
    }
}
