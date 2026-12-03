package org.dave.CompactMachines.machines.tools;

import java.util.Arrays;

/**
 * Pure array helpers for the ticket coordinate layout. Forge tickets store room ids in a fixed-size int array with
 * {@code -1} as the empty slot; keeping that logic separate makes it testable without a live {@code Ticket}.
 */
final class ChunkTicketData {

    static final int EMPTY = -1;

    private ChunkTicketData() {}

    static int[] normalize(int[] stored, int maxDepth) {
        int[] coords = new int[maxDepth];
        Arrays.fill(coords, EMPTY);
        if (stored != null) {
            System.arraycopy(stored, 0, coords, 0, Math.min(stored.length, maxDepth));
        }
        return coords;
    }

    static int firstFreeSlot(int[] coords) {
        for (int i = 0; i < coords.length; i++) {
            if (coords[i] == EMPTY) {
                return i;
            }
        }
        return -1;
    }

    static int findSlot(int[] coords, int coord) {
        for (int i = 0; i < coords.length; i++) {
            if (coords[i] == coord) {
                return i;
            }
        }
        return -1;
    }

    static int countUsedSlots(int[] coords) {
        int used = 0;
        for (int coord : coords) {
            if (coord != EMPTY) {
                used++;
            }
        }
        return used;
    }
}
