package org.dave.CompactMachines.network;

import org.junit.Assert;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class MessageMachinePreviewTest {

    @Test
    public void previewCellsRoundTrip() {
        int[] cells = new int[] { 1, 2, 3, -1, 5, 6, -1, 8, 9 };
        MessageMachinePreviewResponse response = new MessageMachinePreviewResponse(7, 3, cells);

        ByteBuf buffer = Unpooled.buffer();
        response.toBytes(buffer);

        MessageMachinePreviewResponse restored = new MessageMachinePreviewResponse();
        restored.fromBytes(buffer);

        Assert.assertEquals(7, restored.getRoomId());
        Assert.assertEquals(3, restored.getSize());
        Assert.assertArrayEquals(cells, restored.getCells());
    }
}
