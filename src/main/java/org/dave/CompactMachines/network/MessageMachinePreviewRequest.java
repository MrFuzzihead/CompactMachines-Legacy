package org.dave.CompactMachines.network;

import net.minecraft.entity.player.EntityPlayerMP;

import org.dave.CompactMachines.handler.ServerThreadExecutor;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageMachinePreviewRequest implements IMessage, IMessageHandler<MessageMachinePreviewRequest, IMessage> {

    private int roomId;

    public MessageMachinePreviewRequest() {}

    public MessageMachinePreviewRequest(int roomId) {
        this.roomId = roomId;
    }

    @Override
    public IMessage onMessage(final MessageMachinePreviewRequest message, MessageContext ctx) {
        final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
        if (player == null || message.roomId < 0) {
            return null;
        }

        ServerThreadExecutor.execute(new Runnable() {

            @Override
            public void run() {
                MachinePreviewService.send(player, message.roomId);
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
