package delivery;

import java.util.NoSuchElementException;

public class OrderMinHeap {
    private static final int DEFAULT_CAPACITY = 16;

    private Order[] heap;
    private int size;

    // O(1) time, O(C) space where C is the default capacity
    public OrderMinHeap() {
        this.heap = new Order[DEFAULT_CAPACITY];
        this.size = 0;
    }

    // Amortized O(log n) time, worst-case O(n) time when resize copies n elements; O(1) extra space except resize which uses O(n) space
    public void insert(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null.");
        }
        if (size == heap.length) {
            resize();
        }
        heap[size] = order;
        siftUp(size);
        size++;
    }

    // O(1) time
    public Order peekMin() {
        if (size == 0) {
            throw new NoSuchElementException("Heap is empty.");
        }
        return heap[0];
    }

    // O(log n) time
    public Order extractMin() {
        if (size == 0) {
            throw new NoSuchElementException("Heap is empty.");
        }
        Order min = heap[0];
        size--;
        heap[0] = heap[size];
        heap[size] = null;
        if (size > 0) {
            siftDown(0);
        }
        return min;
    }

    // O(1) time
    public int size() {
        return size;
    }

    // O(1) time
    public boolean isEmpty() {
        return size == 0;
    }

    // O(n) time
    boolean isValidHeap() {
        for (int index = 1; index < size; index++) {
            int parentIndex = (index - 1) / 2;
            if (comesBefore(heap[index], heap[parentIndex])) {
                return false;
            }
        }
        return true;
    }

    // O(log n) time
    private void siftUp(int index) {
        while (index > 0) {
            int parentIndex = (index - 1) / 2;
            if (!comesBefore(heap[index], heap[parentIndex])) {
                return;
            }
            swap(index, parentIndex);
            index = parentIndex;
        }
    }

    // O(log n) time
    private void siftDown(int index) {
        while (true) {
            int leftIndex = 2 * index + 1;
            int rightIndex = 2 * index + 2;
            int smallestIndex = index;

            if (leftIndex < size && comesBefore(heap[leftIndex], heap[smallestIndex])) {
                smallestIndex = leftIndex;
            }
            if (rightIndex < size && comesBefore(heap[rightIndex], heap[smallestIndex])) {
                smallestIndex = rightIndex;
            }
            if (smallestIndex == index) {
                return;
            }
            swap(index, smallestIndex);
            index = smallestIndex;
        }
    }

    // O(n) time, O(n) space
    private void resize() {
        Order[] newHeap = new Order[heap.length * 2];
        for (int i = 0; i < size; i++) {
            newHeap[i] = heap[i];
        }
        heap = newHeap;
    }

    // O(1) time
    private void swap(int firstIndex, int secondIndex) {
        Order temp = heap[firstIndex];
        heap[firstIndex] = heap[secondIndex];
        heap[secondIndex] = temp;
    }

    // O(1) time
    private boolean comesBefore(Order left, Order right) {
        int byDeadline = Long.compare(left.deadline(), right.deadline());
        if (byDeadline != 0) {
            return byDeadline < 0;
        }
        return Long.compare(left.arrivalOrder(), right.arrivalOrder()) < 0;
    }
}
