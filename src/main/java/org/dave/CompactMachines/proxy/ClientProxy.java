package org.dave.CompactMachines.proxy;

import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import org.dave.CompactMachines.client.CMClientEventHandler;
import org.dave.CompactMachines.client.network.ClientPlayerRotationHandler;
import org.dave.CompactMachines.client.render.RenderPersonalShrinkingDevice;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.igw.IGWSupportNotifier;
import org.dave.CompactMachines.init.ModItems;
import org.dave.CompactMachines.network.PlayerRotationDispatcher;
import org.dave.CompactMachines.reference.Textures;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInterModComms;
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
        FMLInterModComms.sendMessage("IGWMod", "org.dave.CompactMachines.igw.IGWHandler", "init");
        new IGWSupportNotifier();
    }

    @Override
    public void registerVillagerSkins() {
        VillagerRegistry.instance()
            .registerVillagerSkin(ConfigurationHandler.villagerId, Textures.Entities.VILLAGER);
    }

    @Override
    public void registerRenderers() {
        MinecraftForgeClient.registerItemRenderer(ModItems.psd, new RenderPersonalShrinkingDevice());
    }

    @Override
    public boolean isClient() {
        return true;
    }
}
