package delivery;

import java.util.NoSuchElementException;

public class NodeMinHeap {
    private static final int DEFAULT_CAPACITY = 16;

    private int[] nodes;
    private long[] distances;
    private int size;

    // O(1) time, O(C) space where C is the default capacity
    public NodeMinHeap() {
        this.nodes = new int[DEFAULT_CAPACITY];
        this.distances = new long[DEFAULT_CAPACITY];
        this.size = 0;
    }

    // Amortized O(log n) time, worst-case O(n) time when resize copies n elements; O(1) extra space except resize which uses O(n) space
    public void insert(int node, long distance) {
        if (size == nodes.length) {
            resize();
        }
        nodes[size] = node;
        distances[size] = distance;
        siftUp(size);
        size++;
    }

    // O(1) time
    public int peekMinNode() {
        if (size == 0) {
            throw new NoSuchElementException("Heap is empty.");
        }
        return nodes[0];
    }

    // O(1) time
    public long peekMinDist() {
        if (size == 0) {
            throw new NoSuchElementException("Heap is empty.");
        }
        return distances[0];
    }

    // O(log n) time
    public int extractMinNode() {
        if (size == 0) {
            throw new NoSuchElementException("Heap is empty.");
        }
        int minNode = nodes[0];
        size--;
        nodes[0] = nodes[size];
        distances[0] = distances[size];
        if (size > 0) {
            siftDown(0);
        }
        return minNode;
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
            if (comesBefore(index, parentIndex)) {
                return false;
            }
        }
        return true;
    }

    // O(log n) time
    private void siftUp(int index) {
        while (index > 0) {
            int parentIndex = (index - 1) / 2;
            if (!comesBefore(index, parentIndex)) {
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

            if (leftIndex < size && comesBefore(leftIndex, smallestIndex)) {
                smallestIndex = leftIndex;
            }
            if (rightIndex < size && comesBefore(rightIndex, smallestIndex)) {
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
        int[] newNodes = new int[nodes.length * 2];
        long[] newDistances = new long[distances.length * 2];
        for (int i = 0; i < size; i++) {
            newNodes[i] = nodes[i];
            newDistances[i] = distances[i];
        }
        nodes = newNodes;
        distances = newDistances;
    }

    // O(1) time
    private void swap(int firstIndex, int secondIndex) {
        int tempNode = nodes[firstIndex];
        nodes[firstIndex] = nodes[secondIndex];
        nodes[secondIndex] = tempNode;

        long tempDistance = distances[firstIndex];
        distances[firstIndex] = distances[secondIndex];
        distances[secondIndex] = tempDistance;
    }

    // O(1) time
    private boolean comesBefore(int leftIndex, int rightIndex) {
        int byDistance = Long.compare(distances[leftIndex], distances[rightIndex]);
        if (byDistance != 0) {
            return byDistance < 0;
        }
        return Integer.compare(nodes[leftIndex], nodes[rightIndex]) < 0;
    }
}
