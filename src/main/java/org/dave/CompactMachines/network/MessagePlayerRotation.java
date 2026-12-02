package org.dave.CompactMachines.network;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessagePlayerRotation implements IMessage, IMessageHandler<MessagePlayerRotation, IMessage> {

    float yaw;
    float pitch;

    public MessagePlayerRotation() {}

    public MessagePlayerRotation(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        yaw = buf.readFloat();
        pitch = buf.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
    }

    @Override
    public IMessage onMessage(final MessagePlayerRotation message, MessageContext ctx) {
        // Simple-channel handlers run on the Netty thread in 1.7.10. Rotation is client state, so hand it to the
        // client thread rather than mutating the player from the network thread.
        Minecraft.getMinecraft()
            .func_152344_a(new Runnable() {

                @Override
                public void run() {
                    EntityPlayer player = Minecraft.getMinecraft().thePlayer;
                    if (player != null) {
                        player.rotationYaw = message.yaw;
                        player.rotationPitch = message.pitch;
                    }
                }
            });
        return null;
    }

}
