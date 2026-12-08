package org.dave.CompactMachines.network;

import org.junit.Assert;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class MessageSetMachineNameTest {

    @Test
    public void machineNameRoundTrips() {
        MessageSetMachineName message = new MessageSetMachineName(12, "Storage Room");
        ByteBuf buffer = Unpooled.buffer();
        message.toBytes(buffer);

        MessageSetMachineName restored = new MessageSetMachineName();
        restored.fromBytes(buffer);

        Assert.assertEquals(12, restored.getRoomId());
        Assert.assertEquals("Storage Room", restored.getName());
    }
}
