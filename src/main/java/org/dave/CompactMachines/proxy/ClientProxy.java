package org.dave.CompactMachines.proxy;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import org.dave.CompactMachines.client.CMClientEventHandler;
import org.dave.CompactMachines.client.gui.psd.GuiPSDScreen;
import org.dave.CompactMachines.client.network.ClientMachineAccessHandler;
import org.dave.CompactMachines.client.network.ClientMachinePreviewHandler;
import org.dave.CompactMachines.client.network.ClientPlayerRotationHandler;
import org.dave.CompactMachines.client.render.RenderMachineItem;
import org.dave.CompactMachines.client.render.RenderPersonalShrinkingDevice;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.init.ModItems;
import org.dave.CompactMachines.integration.nei.NEIInfoPages;
import org.dave.CompactMachines.network.MachineAccessClientDispatcher;
import org.dave.CompactMachines.network.MachinePreviewClientDispatcher;
import org.dave.CompactMachines.network.PlayerRotationDispatcher;
import org.dave.CompactMachines.reference.Textures;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.registry.VillagerRegistry;

public class ClientProxy extends CommonProxy {

    @Override
    public void registerHandlers() {
        CMClientEventHandler clientEventHandler = new CMClientEventHandler();
        MinecraftForge.EVENT_BUS.register(clientEventHandler);
        FMLCommonHandler.instance()
            .bus()
            .register(clientEventHandler);

        PlayerRotationDispatcher.setHandler(ClientPlayerRotationHandler::apply);
        MachineAccessClientDispatcher.setHandler(ClientMachineAccessHandler::apply);
        MachinePreviewClientDispatcher.setHandler(ClientMachinePreviewHandler::apply);
        NEIInfoPages.register();
    }

    @Override
    public void openPSDGuide() {
        Minecraft.getMinecraft()
            .displayGuiScreen(new GuiPSDScreen());
    }

    @Override
    public void registerVillagerSkins() {
        VillagerRegistry.instance()
            .registerVillagerSkin(ConfigurationHandler.villagerId, Textures.Entities.VILLAGER);
    }

    @Override
    public void registerRenderers() {
        MinecraftForgeClient.registerItemRenderer(ModItems.psd, new RenderPersonalShrinkingDevice());
        MinecraftForgeClient.registerItemRenderer(
            net.minecraft.item.Item.getItemFromBlock(org.dave.CompactMachines.init.ModBlocks.machine),
            new RenderMachineItem());
    }

    @Override
    public boolean isClient() {
        return true;
    }
}
