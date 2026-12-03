package org.dave.CompactMachines.network;

import java.util.ArrayList;
import java.util.List;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageMachineAccessResponse implements IMessage, IMessageHandler<MessageMachineAccessResponse, IMessage> {

    private int roomId;
    private String ownerName;
    private boolean locked;
    private boolean canManage;
    private String error;
    private List<String> allowlist = new ArrayList<String>();

    public MessageMachineAccessResponse() {}

    public MessageMachineAccessResponse(int roomId, String ownerName, boolean locked, boolean canManage, String error,
        List<String> allowlist) {
        this.roomId = roomId;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.locked = locked;
        this.canManage = canManage;
        this.error = error == null ? "" : error;
        this.allowlist = allowlist == null ? new ArrayList<String>() : allowlist;
    }

    @Override
    public IMessage onMessage(MessageMachineAccessResponse message, MessageContext ctx) {
        MachineAccessClientDispatcher.apply(message);
        return null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        roomId = buf.readInt();
        ownerName = ByteBufUtils.readUTF8String(buf);
        locked = buf.readBoolean();
        canManage = buf.readBoolean();
        error = ByteBufUtils.readUTF8String(buf);
        int count = buf.readShort();
        allowlist = new ArrayList<String>(count);
        for (int i = 0; i < count; i++) {
            allowlist.add(ByteBufUtils.readUTF8String(buf));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(roomId);
        ByteBufUtils.writeUTF8String(buf, ownerName == null ? "" : ownerName);
        buf.writeBoolean(locked);
        buf.writeBoolean(canManage);
        ByteBufUtils.writeUTF8String(buf, error == null ? "" : error);
        buf.writeShort(allowlist.size());
        for (String name : allowlist) {
            ByteBufUtils.writeUTF8String(buf, name == null ? "" : name);
        }
    }

    public int getRoomId() {
        return roomId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public boolean isLocked() {
        return locked;
    }

    public boolean canManage() {
        return canManage;
    }

    public String getError() {
        return error;
    }

    public List<String> getAllowlist() {
        return allowlist;
    }
}
