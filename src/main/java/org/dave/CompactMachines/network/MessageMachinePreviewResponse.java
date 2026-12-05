package org.dave.CompactMachines.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageMachinePreviewResponse
    implements IMessage, IMessageHandler<MessageMachinePreviewResponse, IMessage> {

    private int roomId;
    private int size;
    private int[] cells = new int[0];

    public MessageMachinePreviewResponse() {}

    public MessageMachinePreviewResponse(int roomId, int size, int[] cells) {
        this.roomId = roomId;
        this.size = size;
        this.cells = cells == null ? new int[0] : cells;
    }

    @Override
    public IMessage onMessage(MessageMachinePreviewResponse message, MessageContext ctx) {
        MachinePreviewClientDispatcher.apply(message);
        return null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        roomId = buf.readInt();
        size = buf.readInt();
        int length = buf.readInt();
        cells = new int[length];
        for (int i = 0; i < length; i++) {
            cells[i] = buf.readInt();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(roomId);
        buf.writeInt(size);
        buf.writeInt(cells.length);
        for (int cell : cells) {
            buf.writeInt(cell);
        }
    }

    public int getRoomId() {
        return roomId;
    }

    public int getSize() {
        return size;
    }

    public int[] getCells() {
        return cells;
    }
}
