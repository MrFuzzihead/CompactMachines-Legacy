package org.dave.CompactMachines.network;

import net.minecraft.entity.player.EntityPlayerMP;

import org.dave.CompactMachines.handler.ServerThreadExecutor;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageMachineAccessAction implements IMessage, IMessageHandler<MessageMachineAccessAction, IMessage> {

    public static final int TOGGLE_LOCK = 0;
    public static final int ADD = 1;
    public static final int REMOVE = 2;

    private int roomId;
    private int action;
    private String name;

    public MessageMachineAccessAction() {}

    public MessageMachineAccessAction(int roomId, int action, String name) {
        this.roomId = roomId;
        this.action = action;
        this.name = name == null ? "" : name;
    }

    @Override
    public IMessage onMessage(MessageMachineAccessAction message, MessageContext ctx) {
        final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
        if (player == null || message.roomId < 0 || message.action < TOGGLE_LOCK || message.action > REMOVE) {
            return null;
        }

        final int roomId = message.roomId;
        final int action = message.action;
        final String name = message.name == null ? "" : message.name;
        ServerThreadExecutor.execute(new Runnable() {

            @Override
            public void run() {
                MachineAccessService.apply(player, roomId, action, name);
            }
        });
        return null;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        roomId = buf.readInt();
        action = buf.readByte();
        name = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(roomId);
        buf.writeByte(action);
        ByteBufUtils.writeUTF8String(buf, name == null ? "" : name);
    }
}
