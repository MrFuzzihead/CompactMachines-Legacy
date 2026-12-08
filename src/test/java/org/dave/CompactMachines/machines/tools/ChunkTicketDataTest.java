package org.dave.CompactMachines.machines.tools;

import org.junit.Assert;
import org.junit.Test;

public class ChunkTicketDataTest {

    @Test
    public void aNewTicketStartsWithAllSlotsEmpty() {
        int[] coords = ChunkTicketData.normalize(null, 4);

        Assert.assertArrayEquals(new int[] { -1, -1, -1, -1 }, coords);
    }

    @Test
    public void storedCoordsArePaddedToTheCurrentDepth() {
        int[] coords = ChunkTicketData.normalize(new int[] { 7, 9 }, 4);

        Assert.assertArrayEquals(new int[] { 7, 9, -1, -1 }, coords);
    }

    @Test
    public void anOldOversizedTicketIsTruncatedToTheCurrentDepth() {
        int[] coords = ChunkTicketData.normalize(new int[] { 1, 2, 3, 4, 5 }, 3);

        Assert.assertArrayEquals(new int[] { 1, 2, 3 }, coords);
    }

    @Test
    public void freeSlotAndLookupUseTheEmptySentinel() {
        int[] coords = new int[] { 4, -1, 8, -1 };

        Assert.assertEquals(1, ChunkTicketData.firstFreeSlot(coords));
        Assert.assertEquals(2, ChunkTicketData.findSlot(coords, 8));
        Assert.assertEquals(-1, ChunkTicketData.findSlot(coords, 99));
        Assert.assertEquals(2, ChunkTicketData.countUsedSlots(coords));
    }

    @Test
    public void aFullTicketHasNoFreeSlot() {
        int[] coords = new int[] { 1, 2 };

        Assert.assertEquals(-1, ChunkTicketData.firstFreeSlot(coords));
        Assert.assertEquals(2, ChunkTicketData.countUsedSlots(coords));
    }
}
