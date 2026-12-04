package org.dave.CompactMachines.network;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.ChunkCoordinates;

import org.dave.CompactMachines.machines.MachineSaveData;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageMachinePositions implements IMessage, IMessageHandler<MessageMachinePositions, IMessage> {

    private Map<Integer, ChunkCoordinates> positions = new HashMap<Integer, ChunkCoordinates>();
    private Map<Integer, Integer> sizes = new HashMap<Integer, Integer>();

    public MessageMachinePositions() {}

    public MessageMachinePositions(Map<Integer, ChunkCoordinates> positions, Map<Integer, Integer> sizes) {
        this.positions = new HashMap<Integer, ChunkCoordinates>(positions);
        this.sizes = new HashMap<Integer, Integer>(sizes);
    }

    @Override
    public IMessage onMessage(MessageMachinePositions message, MessageContext ctx) {
        MachineSaveData.setClientRoomPositions(message.positions, message.sizes);
        return null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        positions = new HashMap<Integer, ChunkCoordinates>();
        sizes = new HashMap<Integer, Integer>();
        int count = buf.readShort();
        for (int i = 0; i < count; i++) {
            int id = buf.readInt();
            positions.put(id, new ChunkCoordinates(buf.readInt(), buf.readInt(), buf.readInt()));
            sizes.put(id, Integer.valueOf(buf.readByte()));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeShort(positions.size());
        for (Map.Entry<Integer, ChunkCoordinates> entry : positions.entrySet()) {
            buf.writeInt(entry.getKey());
            buf.writeInt(entry.getValue().posX);
            buf.writeInt(entry.getValue().posY);
            buf.writeInt(entry.getValue().posZ);
            Integer size = sizes.get(entry.getKey());
            buf.writeByte(size == null ? 0 : size.intValue());
        }
    }
}
