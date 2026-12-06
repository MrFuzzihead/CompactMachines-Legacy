package org.dave.CompactMachines.network;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageMachinePreviewResponse
    implements IMessage, IMessageHandler<MessageMachinePreviewResponse, IMessage> {

    private int roomId;
    private int size;
    private int[] cells = new int[0];
    private int[] tilePositions = new int[0];
    private String[] tileTypes = new String[0];
    private int[] entityPositions = new int[0];
    private String[] entityTypes = new String[0];

    public MessageMachinePreviewResponse() {}

    public MessageMachinePreviewResponse(int roomId, int size, int[] cells, int[] tilePositions, String[] tileTypes,
        int[] entityPositions, String[] entityTypes) {
        this.roomId = roomId;
        this.size = size;
        this.cells = cells == null ? new int[0] : cells;
        this.tilePositions = tilePositions == null ? new int[0] : tilePositions;
        this.tileTypes = tileTypes == null ? new String[0] : tileTypes;
        this.entityPositions = entityPositions == null ? new int[0] : entityPositions;
        this.entityTypes = entityTypes == null ? new String[0] : entityTypes;
    }

    public MessageMachinePreviewResponse(int roomId, int size, int[] cells) {
        this(roomId, size, cells, null, null, null, null);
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
        cells = readIntArray(buf);
        tilePositions = readIntArray(buf);
        tileTypes = readStringArray(buf);
        entityPositions = readIntArray(buf);
        entityTypes = readStringArray(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(roomId);
        buf.writeInt(size);
        writeIntArray(buf, cells);
        writeIntArray(buf, tilePositions);
        writeStringArray(buf, tileTypes);
        writeIntArray(buf, entityPositions);
        writeStringArray(buf, entityTypes);
    }

    private static void writeIntArray(ByteBuf buf, int[] values) {
        buf.writeInt(values.length);
        for (int value : values) {
            buf.writeInt(value);
        }
    }

    private static int[] readIntArray(ByteBuf buf) {
        int length = buf.readInt();
        int[] values = new int[length];
        for (int i = 0; i < length; i++) {
            values[i] = buf.readInt();
        }
        return values;
    }

    private static void writeStringArray(ByteBuf buf, String[] values) {
        buf.writeInt(values.length);
        for (String value : values) {
            ByteBufUtils.writeUTF8String(buf, value == null ? "" : value);
        }
    }

    private static String[] readStringArray(ByteBuf buf) {
        int length = buf.readInt();
        String[] values = new String[length];
        for (int i = 0; i < length; i++) {
            values[i] = ByteBufUtils.readUTF8String(buf);
        }
        return values;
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

    public int[] getTilePositions() {
        return tilePositions;
    }

    public String[] getTileTypes() {
        return tileTypes;
    }

    public int[] getEntityPositions() {
        return entityPositions;
    }

    public String[] getEntityTypes() {
        return entityTypes;
    }
}
