package org.dave.CompactMachines.network;

import org.junit.Assert;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class MessageMachinePreviewTest {

    @Test
    public void previewCellsAndMarkersRoundTrip() {
        int[] cells = new int[] { 1, 2, 3, -1, 5, 6, -1, 8, 9 };
        int[] tilePositions = new int[] { 1, 2, 3 };
        String[] tileTypes = new String[] { "TileEntityChest" };
        int[] entityPositions = new int[] { 4, 5, 6 };
        String[] entityTypes = new String[] { "Pig" };
        MessageMachinePreviewResponse response = new MessageMachinePreviewResponse(
            7,
            3,
            cells,
            tilePositions,
            tileTypes,
            entityPositions,
            entityTypes);

        ByteBuf buffer = Unpooled.buffer();
        response.toBytes(buffer);

        MessageMachinePreviewResponse restored = new MessageMachinePreviewResponse();
        restored.fromBytes(buffer);

        Assert.assertEquals(7, restored.getRoomId());
        Assert.assertEquals(3, restored.getSize());
        Assert.assertArrayEquals(cells, restored.getCells());
        Assert.assertArrayEquals(tilePositions, restored.getTilePositions());
        Assert.assertArrayEquals(tileTypes, restored.getTileTypes());
        Assert.assertArrayEquals(entityPositions, restored.getEntityPositions());
        Assert.assertArrayEquals(entityTypes, restored.getEntityTypes());
    }
}
