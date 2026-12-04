package org.dave.CompactMachines.client.network;

import net.minecraft.client.Minecraft;

import org.dave.CompactMachines.client.gui.inventory.GuiMachineAccess;
import org.dave.CompactMachines.network.MessageMachineAccessResponse;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ClientMachineAccessHandler {

    private ClientMachineAccessHandler() {}

    public static void open(final int roomId) {
        Minecraft.getMinecraft()
            .func_152344_a(new Runnable() {

                @Override
                public void run() {
                    Minecraft.getMinecraft()
                        .displayGuiScreen(new GuiMachineAccess(roomId));
                }
            });
    }

    public static void apply(final MessageMachineAccessResponse response) {
        Minecraft.getMinecraft()
            .func_152344_a(new Runnable() {

                @Override
                public void run() {
                    if (Minecraft.getMinecraft().currentScreen instanceof GuiMachineAccess) {
                        ((GuiMachineAccess) Minecraft.getMinecraft().currentScreen).apply(response);
                    }
                }
            });
    }
}
