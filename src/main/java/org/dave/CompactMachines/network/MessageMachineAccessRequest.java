package org.dave.CompactMachines.network;

import net.minecraft.entity.player.EntityPlayerMP;

import org.dave.CompactMachines.handler.ServerThreadExecutor;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageMachineAccessRequest implements IMessage, IMessageHandler<MessageMachineAccessRequest, IMessage> {

    private int roomId;

    public MessageMachineAccessRequest() {}

    public MessageMachineAccessRequest(int roomId) {
        this.roomId = roomId;
    }

    @Override
    public IMessage onMessage(MessageMachineAccessRequest message, MessageContext ctx) {
        final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
        if (player == null || message.roomId < 0) {
            return null;
        }

        final int roomId = message.roomId;
        ServerThreadExecutor.execute(new Runnable() {

            @Override
            public void run() {
                MachineAccessService.send(player, roomId);
            }
        });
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
}
