package org.dave.CompactMachines.network;

import net.minecraft.entity.player.EntityPlayerMP;

import org.dave.CompactMachines.handler.ServerThreadExecutor;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Client request to rename the machine in a room. */
public class MessageSetMachineName implements IMessage, IMessageHandler<MessageSetMachineName, IMessage> {

    private int roomId;
    private String name;

    public MessageSetMachineName() {}

    public MessageSetMachineName(int roomId, String name) {
        this.roomId = roomId;
        this.name = name == null ? "" : name;
    }

    @Override
    public IMessage onMessage(MessageSetMachineName message, MessageContext ctx) {
        final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
        if (player == null || message.roomId < 0) {
            return null;
        }

        final int roomId = message.roomId;
        final String name = message.name == null ? "" : message.name;
        ServerThreadExecutor.execute(new Runnable() {

            @Override
            public void run() {
                MachineNameService.apply(player, roomId, name);
            }
        });
        return null;
    }

    public int getRoomId() {
        return roomId;
    }

    public String getName() {
        return name;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        roomId = buf.readInt();
        name = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(roomId);
        ByteBufUtils.writeUTF8String(buf, name == null ? "" : name);
    }
}
