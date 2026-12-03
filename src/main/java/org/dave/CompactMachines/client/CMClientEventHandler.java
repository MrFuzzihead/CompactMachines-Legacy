package org.dave.CompactMachines.client;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.machines.world.DimensionRegistration;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.utility.LogHelper;

import cpw.mods.fml.client.event.ConfigChangedEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/**
 * Client-only event handlers. Keeping these out of {@code CMEventHandler} prevents client-only event classes from
 * participating in the dedicated-server registration path.
 */
public class CMClientEventHandler {

    @SubscribeEvent
    public void onItemTooltip(ItemTooltipEvent event) {
        if (event.itemStack.getItem() instanceof ItemBlock) {
            ItemBlock itemBlock = (ItemBlock) event.itemStack.getItem();
            Block holding = itemBlock.field_150939_a;
            if (holding == ModBlocks.interfaceblockcreative || holding == ModBlocks.innerwallcreative) {
                event.toolTip.add(EnumChatFormatting.DARK_GREEN + "-- Creative Mode Fake Block --");
                event.toolTip.add(EnumChatFormatting.RED + "You can only remove these blocks");
                event.toolTip.add(EnumChatFormatting.RED + "while holding an Atom Shrinking");
                event.toolTip.add(EnumChatFormatting.RED + "Module in Creative mode!");
            }
        }
    }

    @SubscribeEvent
    public void onClientDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        if (ConfigurationHandler.isServerConfig) {
            DimensionRegistration.unregister();

            ConfigurationHandler.reload();
            ConfigurationHandler.isServerConfig = false;
            LogHelper.info("Restored original dimension id: " + ConfigurationHandler.dimensionId);
        }
    }

    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (event.modID.equals(Reference.MOD_ID)) {
            ConfigurationHandler.saveConfiguration();
        }
    }
}
