package org.dave.CompactMachines.network;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.ChunkCoordinates;

import org.dave.CompactMachines.machines.MachineSaveData;
import org.junit.Assert;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class MessageMachinePositionsTest {

    @Test
    public void positionAndSizeMapsRoundTrip() {
        Map<Integer, ChunkCoordinates> positions = new HashMap<Integer, ChunkCoordinates>();
        positions.put(3, new ChunkCoordinates(256, 40, 64));
        Map<Integer, Integer> sizes = new HashMap<Integer, Integer>();
        sizes.put(3, 4);

        ByteBuf buffer = Unpooled.buffer();
        new MessageMachinePositions(positions, sizes).toBytes(buffer);

        MessageMachinePositions restored = new MessageMachinePositions();
        restored.fromBytes(buffer);
        restored.onMessage(restored, null);

        Assert.assertEquals(256, MachineSaveData.getClientRoomOrigin(3).posX);
        Assert.assertEquals(3, MachineSaveData.getClientRoomIdAt(260, 44, 68));
    }
}
