package org.dave.CompactMachines.client.network;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Client-only half of {@link org.dave.CompactMachines.network.MessagePlayerRotation}. Keeping the Minecraft reference
 * out of the common message class avoids loading client classes when the dedicated server registers the packet.
 */
@SideOnly(Side.CLIENT)
public final class ClientPlayerRotationHandler {

    private ClientPlayerRotationHandler() {}

    public static void apply(final float yaw, final float pitch) {
        Minecraft.getMinecraft()
            .func_152344_a(new Runnable() {

                @Override
                public void run() {
                    EntityPlayer player = Minecraft.getMinecraft().thePlayer;
                    if (player != null) {
                        player.rotationYaw = yaw;
                        player.rotationPitch = pitch;
                    }
                }
            });
    }
}
