package delivery;

final class RiderNode {
    final int key;
    Rider value;
    RiderNode next;

    // O(1) time
    RiderNode(int key, Rider value, RiderNode next) {
        this.key = key;
        this.value = value;
        this.next = next;
    }
}
