package org.dave.CompactMachines.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageOpenMachineAccess implements IMessage, IMessageHandler<MessageOpenMachineAccess, IMessage> {

    private int roomId;

    public MessageOpenMachineAccess() {}

    public MessageOpenMachineAccess(int roomId) {
        this.roomId = roomId;
    }

    @Override
    public IMessage onMessage(MessageOpenMachineAccess message, MessageContext ctx) {
        MachineAccessClientDispatcher.open(message.roomId);
        return null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        roomId = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(roomId);
    }

    public int getRoomId() {
        return roomId;
    }
}
