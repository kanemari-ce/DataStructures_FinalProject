package delivery;

public class RiderTable {
    private static final int DEFAULT_CAPACITY = 16;
    private static final int LOAD_FACTOR_NUMERATOR = 3;
    private static final int LOAD_FACTOR_DENOMINATOR = 4;

    private RiderNode[] buckets;
    private int size;

    // O(C) time, O(C) space where C is the default capacity
    public RiderTable() {
        this.buckets = new RiderNode[DEFAULT_CAPACITY];
        this.size = 0;
    }

    // O(C) time, O(C) space where C is the initial capacity
    public RiderTable(int initialCapacity) {
        if (initialCapacity < 1) {
            throw new IllegalArgumentException("Initial capacity must be at least 1.");
        }
        this.buckets = new RiderNode[initialCapacity];
        this.size = 0;
    }

    // Amortized O(1) expected time, worst-case O(R) when no resize is needed and O(C + R) when resize rehashes all entries;
    // O(1) extra space except resize which uses O(C) space for the new bucket array
    public void put(int key, Rider value) {
        if (value == null) {
            throw new IllegalArgumentException("Value cannot be null.");
        }

        int bucketIndex = index(key, buckets.length);
        RiderNode current = buckets[bucketIndex];
        while (current != null) {
            if (current.key == key) {
                current.value = value;
                return;
            }
            current = current.next;
        }

        if ((long) (size + 1) * LOAD_FACTOR_DENOMINATOR > (long) buckets.length * LOAD_FACTOR_NUMERATOR) {
            resize();
            bucketIndex = index(key, buckets.length);
        }

        buckets[bucketIndex] = new RiderNode(key, value, buckets[bucketIndex]);
        size++;
    }

    // O(1) expected time, O(R) worst-case time where R is the number of entries in the bucket
    public Rider get(int key) {
        int bucketIndex = index(key, buckets.length);
        RiderNode current = buckets[bucketIndex];
        while (current != null) {
            if (current.key == key) {
                return current.value;
            }
            current = current.next;
        }
        return null;
    }

    // O(1) expected time, O(R) worst-case time where R is the number of entries in the bucket
    public boolean containsKey(int key) {
        int bucketIndex = index(key, buckets.length);
        RiderNode current = buckets[bucketIndex];
        while (current != null) {
            if (current.key == key) {
                return true;
            }
            current = current.next;
        }
        return false;
    }

    // O(1) expected time, O(R) worst-case time where R is the number of entries in the bucket
    public Rider remove(int key) {
        int bucketIndex = index(key, buckets.length);
        RiderNode previous = null;
        RiderNode current = buckets[bucketIndex];
        while (current != null) {
            if (current.key == key) {
                if (previous == null) {
                    buckets[bucketIndex] = current.next;
                } else {
                    previous.next = current.next;
                }
                current.next = null;
                size--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    // O(1) time
    public int size() {
        return size;
    }

    // O(1) time
    public boolean isEmpty() {
        return size == 0;
    }

    // O(1) time
    public int capacity() {
        return buckets.length;
    }

    // O(C + R) time, O(R) space where C is bucket capacity and R is the number of stored entries
    public int[] keys() {
        int[] result = new int[size];
        int resultIndex = 0;
        for (int i = 0; i < buckets.length; i++) {
            RiderNode current = buckets[i];
            while (current != null) {
                result[resultIndex] = current.key;
                resultIndex++;
                current = current.next;
            }
        }
        return result;
    }

    // O(C + R) expected time, O(C + R^2) worst-case time for nested duplicate checks within buckets; O(1) extra space
    boolean isValidState() {
        if (buckets.length < 1) {
            return false;
        }

        int count = 0;
        for (int i = 0; i < buckets.length; i++) {
            RiderNode current = buckets[i];
            while (current != null) {
                if (current.value == null) {
                    return false;
                }
                if (index(current.key, buckets.length) != i) {
                    return false;
                }

                RiderNode other = current.next;
                while (other != null) {
                    if (other.key == current.key) {
                        return false;
                    }
                    other = other.next;
                }

                count++;
                current = current.next;
            }
        }

        return count == size;
    }

    // O(C + R) time, O(C) space where C is the old bucket count and R is the number of stored entries
    private void resize() {
        RiderNode[] newBuckets = new RiderNode[buckets.length * 2];
        for (int i = 0; i < buckets.length; i++) {
            RiderNode current = buckets[i];
            while (current != null) {
                RiderNode next = current.next;
                int newIndex = index(current.key, newBuckets.length);
                current.next = newBuckets[newIndex];
                newBuckets[newIndex] = current;
                current = next;
            }
        }
        buckets = newBuckets;
    }

    // O(1) time
    private int index(int key, int bucketCount) {
        return Math.floorMod(key, bucketCount);
    }
}
