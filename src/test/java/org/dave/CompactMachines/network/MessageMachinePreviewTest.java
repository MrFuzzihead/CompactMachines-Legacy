package org.dave.CompactMachines.network;

import org.junit.Assert;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class MessageMachinePreviewTest {

    @Test
    public void previewCellsRoundTrip() {
        int[] cells = new int[] { 1, 0, 4, 2, 3, 5, -1, -1, -1 };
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
