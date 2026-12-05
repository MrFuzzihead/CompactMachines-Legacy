package org.dave.CompactMachines.client;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.init.ModItems;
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
        ItemStack stack = event.itemStack;
        if (stack == null) {
            return;
        }

        if (stack.getItem() instanceof ItemBlock) {
            Block holding = ((ItemBlock) stack.getItem()).field_150939_a;
            if (holding == ModBlocks.interfaceblockcreative || holding == ModBlocks.innerwallcreative) {
                event.toolTip.add(EnumChatFormatting.RED + StatCollector.translateToLocal("tooltip.cm:creative.usage"));
                return;
            }

            String blockTooltip = blockTooltipKey(holding);
            if (blockTooltip != null) {
                event.toolTip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal(blockTooltip));
            }
            return;
        }

        String itemTooltip = itemTooltipKey(stack.getItem());
        if (itemTooltip != null) {
            event.toolTip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal(itemTooltip));
        }
    }

    private static String blockTooltipKey(Block block) {
        if (block == ModBlocks.machine) {
            return "tooltip.cm:machine.usage";
        }
        if (block == ModBlocks.interfaceblock || block == ModBlocks.interfaceblockdecor) {
            return "tooltip.cm:interface.usage";
        }
        if (block == ModBlocks.innerwall || block == ModBlocks.innerwalldecor) {
            return "tooltip.cm:innerwall.usage";
        }
        if (block == ModBlocks.tunnel) {
            return "tooltip.cm:tunnel.usage";
        }
        if (block == ModBlocks.redstonetunnel) {
            return "tooltip.cm:redstonetunnel.usage";
        }
        if (block == ModBlocks.resizingcube) {
            return "tooltip.cm:resizingcube.usage";
        }
        return null;
    }

    private static String itemTooltipKey(Item item) {
        if (item == ModItems.psd) {
            return "tooltip.cm:psd.usage";
        }
        if (item == ModItems.quantumentangler) {
            return "tooltip.cm:entangler.usage";
        }
        if (item == ModItems.interfaceitem) {
            return "tooltip.cm:interfaceitem.usage";
        }
        if (item == ModItems.tunneltool) {
            return "tooltip.cm:tunneltool.usage";
        }
        if (item == ModItems.redstonetunneltool) {
            return "tooltip.cm:redstonetunneltool.usage";
        }
        if (item == ModItems.shrinker || item == ModItems.enlarger) {
            return "tooltip.cm:atom.usage";
        }
        return null;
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
