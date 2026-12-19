package delivery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RiderTableTest {
    @Test
    void emptyTableHasDefaultState() {
        RiderTable table = new RiderTable();

        assertEquals(16, table.capacity());
        assertEquals(0, table.size());
        assertTrue(table.isEmpty());
        assertNotNull(table.keys());
        assertEquals(0, table.keys().length);
        assertNull(table.get(0));
        assertNull(table.get(42));
        assertNull(table.remove(0));
        assertFalse(table.containsKey(0));
        assertFalse(table.containsKey(42));
    }

    @Test
    void customConstructorAcceptsValidCapacities() {
        RiderTable one = new RiderTable(1);
        assertEquals(1, one.capacity());
        assertEquals(0, one.size());
        assertTrue(one.isEmpty());

        RiderTable eight = new RiderTable(8);
        assertEquals(8, eight.capacity());
        assertTrue(eight.isEmpty());

        RiderTable large = new RiderTable(64);
        assertEquals(64, large.capacity());
        assertTrue(large.isEmpty());
    }

    @Test
    void customConstructorRejectsZeroAndNegativeCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new RiderTable(0));
        assertThrows(IllegalArgumentException.class, () -> new RiderTable(-1));
        assertThrows(IllegalArgumentException.class, () -> new RiderTable(-16));
    }

    @Test
    void putGetAndContainsKeyWorkForBasicEntries() {
        RiderTable table = new RiderTable();
        Rider r10 = rider(10, 100);
        Rider r20 = rider(20, 200);
        Rider r30 = rider(30, 300);

        table.put(10, r10);
        table.put(20, r20);
        table.put(30, r30);

        assertEquals(3, table.size());
        assertFalse(table.isEmpty());
        assertSame(r10, table.get(10));
        assertSame(r20, table.get(20));
        assertSame(r30, table.get(30));
        assertTrue(table.containsKey(10));
        assertTrue(table.containsKey(20));
        assertTrue(table.containsKey(30));
        assertFalse(table.containsKey(40));
        assertNull(table.get(40));
        assertTrue(table.isValidState());
    }

    @Test
    void putNullThrowsAndDoesNotMutateOrResize() {
        RiderTable table = new RiderTable(2);
        Rider original = rider(1, 5);
        table.put(1, original);
        int capacityBefore = table.capacity();
        int sizeBefore = table.size();

        assertThrows(IllegalArgumentException.class, () -> table.put(2, null));

        assertEquals(sizeBefore, table.size());
        assertEquals(capacityBefore, table.capacity());
        assertSame(original, table.get(1));
        assertFalse(table.containsKey(2));
        assertNull(table.get(2));

        table.put(2, rider(2, 6));
        table.put(3, rider(3, 7));
        assertEquals(4, table.capacity());
        int sizeAtThreshold = table.size();
        int capacityAtThreshold = table.capacity();

        assertThrows(IllegalArgumentException.class, () -> table.put(99, null));

        assertEquals(sizeAtThreshold, table.size());
        assertEquals(capacityAtThreshold, table.capacity());
        assertFalse(table.containsKey(99));
        assertKeysContainExactly(table, new int[] {1, 2, 3});
    }

    @Test
    void overwriteExistingKeyUpdatesValueWithoutResizingOrGrowingSize() {
        RiderTable table = new RiderTable(16);
        fillDistinctKeys(table, 12, 1000);
        assertEquals(12, table.size());
        assertEquals(16, table.capacity());

        Rider replacement = rider(999, 77);
        table.put(0, replacement);

        assertEquals(12, table.size());
        assertEquals(16, table.capacity());
        assertSame(replacement, table.get(0));
        assertTrue(table.containsKey(0));
        assertKeysContainExactly(table, range(0, 12));
    }

    @Test
    void collisionsStoreAllEntriesAndRemoveHeadMiddleTailSafely() {
        RiderTable table = new RiderTable(16);
        Rider r0 = rider(1, 0);
        Rider r16 = rider(2, 16);
        Rider r32 = rider(3, 32);
        Rider r48 = rider(4, 48);

        table.put(0, r0);
        table.put(16, r16);
        table.put(32, r32);
        table.put(48, r48);
        assertEquals(4, table.size());
        assertSame(r0, table.get(0));
        assertSame(r16, table.get(16));
        assertSame(r32, table.get(32));
        assertSame(r48, table.get(48));

        assertSame(r48, table.remove(48));
        assertEquals(3, table.size());
        assertNull(table.get(48));
        assertFalse(table.containsKey(48));
        assertSame(r0, table.get(0));
        assertSame(r16, table.get(16));
        assertSame(r32, table.get(32));

        assertSame(r16, table.remove(16));
        assertEquals(2, table.size());
        assertNull(table.get(16));
        assertFalse(table.containsKey(16));
        assertSame(r0, table.get(0));
        assertSame(r32, table.get(32));

        assertSame(r0, table.remove(0));
        assertEquals(1, table.size());
        assertNull(table.get(0));
        assertFalse(table.containsKey(0));
        assertSame(r32, table.get(32));

        assertSame(r32, table.remove(32));
        assertEquals(0, table.size());
        assertTrue(table.isEmpty());
        assertNull(table.get(32));
    }

    @Test
    void negativeAndExtremeKeysUseMathFloorMod() {
        RiderTable table = new RiderTable(16);
        Rider min = rider(1, 1);
        Rider minusOne = rider(2, 2);
        Rider minusSixteen = rider(3, 3);
        Rider minusSeventeen = rider(4, 4);
        Rider fifteen = rider(5, 15);

        table.put(Integer.MIN_VALUE, min);
        table.put(-1, minusOne);
        table.put(-16, minusSixteen);
        table.put(-17, minusSeventeen);
        table.put(15, fifteen);

        assertEquals(5, table.size());
        assertSame(min, table.get(Integer.MIN_VALUE));
        assertSame(minusOne, table.get(-1));
        assertSame(minusSixteen, table.get(-16));
        assertSame(minusSeventeen, table.get(-17));
        assertSame(fifteen, table.get(15));

        assertTrue(table.containsKey(Integer.MIN_VALUE));
        assertTrue(table.containsKey(-1));
        assertTrue(table.containsKey(-16));
        assertTrue(table.containsKey(-17));
        assertTrue(table.containsKey(15));

        assertNull(table.get(0));
        assertNull(table.get(1));
        assertFalse(table.containsKey(1));

        assertSame(minusOne, table.remove(-1));
        assertNull(table.get(-1));
        assertFalse(table.containsKey(-1));
        assertSame(minusSeventeen, table.get(-17));
        assertSame(fifteen, table.get(15));
        assertSame(min, table.get(Integer.MIN_VALUE));
        assertSame(minusSixteen, table.get(-16));
    }

    @Test
    void exactResizeThresholdUsesSizeTimesFourGreaterThanCapacityTimesThree() {
        RiderTable table = new RiderTable(16);

        for (int i = 0; i < 12; i++) {
            table.put(i, rider(100 + i, i));
        }
        assertEquals(12, table.size());
        assertEquals(16, table.capacity());

        Rider replacement = rider(999, 999);
        table.put(5, replacement);
        assertEquals(12, table.size());
        assertEquals(16, table.capacity());
        assertSame(replacement, table.get(5));

        table.put(12, rider(112, 12));
        assertEquals(13, table.size());
        assertEquals(32, table.capacity());

        for (int i = 0; i < 13; i++) {
            if (i == 5) {
                assertSame(replacement, table.get(i), "Overwritten entry lost after resize at key " + i);
            } else {
                Rider value = table.get(i);
                assertNotNull(value, "Missing key after resize: " + i);
                assertEquals(100 + i, value.id(), "Wrong rider after resize for key " + i);
                assertEquals(i, value.location(), "Wrong location after resize for key " + i);
            }
        }
        assertKeysContainExactly(table, range(0, 13));
    }

    @Test
    void tableDoesNotShrinkAfterRemovals() {
        RiderTable table = new RiderTable(16);
        for (int i = 0; i < 13; i++) {
            table.put(i, rider(200 + i, i));
        }
        assertEquals(32, table.capacity());
        assertEquals(13, table.size());

        for (int i = 0; i < 13; i++) {
            assertNotNull(table.remove(i));
        }

        assertEquals(0, table.size());
        assertTrue(table.isEmpty());
        assertEquals(32, table.capacity());
        assertEquals(0, table.keys().length);

        for (int i = 0; i < 13; i++) {
            assertNull(table.get(i));
            assertFalse(table.containsKey(i));
        }
    }

    @Test
    void keysReturnsAllStoredKeysAndDefensiveCopy() {
        RiderTable table = new RiderTable(16);
        table.put(10, rider(1, 10));
        table.put(26, rider(2, 26));
        table.put(-6, rider(3, -6));
        table.put(5, rider(4, 5));

        assertKeysContainExactly(table, new int[] {10, 26, -6, 5});

        Rider updated = rider(99, 99);
        table.put(26, updated);
        assertEquals(4, table.size());
        assertSame(updated, table.get(26));
        assertKeysContainExactly(table, new int[] {10, 26, -6, 5});

        assertSame(updated, table.remove(26));
        assertEquals(3, table.size());
        assertKeysContainExactly(table, new int[] {10, -6, 5});

        int[] snapshot = table.keys();
        assertEquals(3, snapshot.length);
        snapshot[0] = 123456;
        snapshot[1] = -999;
        snapshot[2] = 42;

        assertKeysContainExactly(table, new int[] {10, -6, 5});
        assertTrue(table.containsKey(10));
        assertTrue(table.containsKey(-6));
        assertTrue(table.containsKey(5));
        assertFalse(table.containsKey(123456));
    }

    @Test
    void reinsertingAfterResizeAndRemovalWorksForCollidingAndNegativeKeys() {
        RiderTable table = new RiderTable(16);
        for (int i = 0; i < 13; i++) {
            table.put(i, rider(300 + i, i));
        }
        assertEquals(32, table.capacity());

        assertNotNull(table.remove(0));
        assertNotNull(table.remove(16 % 32));
        assertNotNull(table.remove(12));
        assertEquals(10, table.size());

        Rider minusOne = rider(401, -1);
        Rider minusSeventeen = rider(402, -17);
        Rider sixteen = rider(416, 16);
        Rider zero = rider(400, 0);
        Rider twelve = rider(412, 12);

        table.put(-1, minusOne);
        table.put(-17, minusSeventeen);
        table.put(16, sixteen);
        table.put(0, zero);
        table.put(12, twelve);

        assertEquals(15, table.size());
        assertEquals(32, table.capacity());
        assertSame(minusOne, table.get(-1));
        assertSame(minusSeventeen, table.get(-17));
        assertSame(sixteen, table.get(16));
        assertSame(zero, table.get(0));
        assertSame(twelve, table.get(12));

        for (int i = 1; i <= 11; i++) {
            assertNotNull(table.get(i), "Missing preserved key " + i);
        }

        Rider replaced = rider(999, 99);
        table.put(-1, replaced);
        assertSame(replaced, table.get(-1));
        assertEquals(15, table.size());
        assertEquals(32, table.capacity());
        assertTrue(table.containsKey(-17));
        assertTrue(table.containsKey(16));
    }

    @Test
    void removeMissingKeyReturnsNullAndKeepsState() {
        RiderTable table = new RiderTable(16);
        table.put(1, rider(1, 1));
        table.put(17, rider(2, 17));

        assertNull(table.remove(33));
        assertEquals(2, table.size());
        assertSame(1, table.get(1).id());
        assertSame(2, table.get(17).id());
        assertKeysContainExactly(table, new int[] {1, 17});
    }

    private static Rider rider(int id, int location) {
        return new Rider(id, location);
    }

    private static void fillDistinctKeys(RiderTable table, int count, int idBase) {
        for (int i = 0; i < count; i++) {
            table.put(i, rider(idBase + i, i));
        }
    }

    private static int[] range(int startInclusive, int endExclusive) {
        int[] values = new int[endExclusive - startInclusive];
        for (int i = 0; i < values.length; i++) {
            values[i] = startInclusive + i;
        }
        return values;
    }

    private static void assertKeysContainExactly(RiderTable table, int[] expected) {
        int[] actual = table.keys();
        assertNotNull(actual);
        assertEquals(table.size(), actual.length, "keys() length must equal size()");
        assertEquals(expected.length, actual.length, "Unexpected key count");

        boolean[] used = new boolean[actual.length];
        for (int i = 0; i < expected.length; i++) {
            int foundIndex = -1;
            for (int j = 0; j < actual.length; j++) {
                if (!used[j] && actual[j] == expected[i]) {
                    foundIndex = j;
                    break;
                }
            }
            assertTrue(foundIndex >= 0, "Missing expected key: " + expected[i]);
            used[foundIndex] = true;
        }

        for (int i = 0; i < used.length; i++) {
            assertTrue(used[i], "Unexpected duplicate or extra key at index " + i);
        }

        for (int i = 0; i < expected.length; i++) {
            assertTrue(table.containsKey(expected[i]), "containsKey missing for key " + expected[i]);
            assertNotNull(table.get(expected[i]), "get returned null for key " + expected[i]);
        }
    }
}
