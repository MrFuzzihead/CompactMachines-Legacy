package org.dave.CompactMachines.client.network;

import net.minecraft.client.Minecraft;

import org.dave.CompactMachines.client.gui.inventory.GuiMachine;
import org.dave.CompactMachines.client.gui.inventory.GuiMachinePreview;
import org.dave.CompactMachines.network.MessageMachinePreviewResponse;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ClientMachinePreviewHandler {

    private ClientMachinePreviewHandler() {}

    public static void apply(final MessageMachinePreviewResponse response) {
        Minecraft.getMinecraft()
            .func_152344_a(new Runnable() {

                @Override
                public void run() {
                    if (Minecraft.getMinecraft().currentScreen instanceof GuiMachinePreview) {
                        ((GuiMachinePreview) Minecraft.getMinecraft().currentScreen).applyPreview(response);
                    } else if (Minecraft.getMinecraft().currentScreen instanceof GuiMachine) {
                        ((GuiMachine) Minecraft.getMinecraft().currentScreen).applyPreview(response);
                    }
                }
            });
    }
}
