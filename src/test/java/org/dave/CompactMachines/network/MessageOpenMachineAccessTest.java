package org.dave.CompactMachines.network;

import org.junit.Assert;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class MessageOpenMachineAccessTest {

    @Test
    public void roomIdRoundTrips() {
        ByteBuf buffer = Unpooled.buffer();
        new MessageOpenMachineAccess(42).toBytes(buffer);

        MessageOpenMachineAccess restored = new MessageOpenMachineAccess();
        restored.fromBytes(buffer);
        Assert.assertEquals(42, restored.getRoomId());
    }
}
