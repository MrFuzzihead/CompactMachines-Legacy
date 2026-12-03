package org.dave.CompactMachines.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;

import org.dave.CompactMachines.block.BlockMachine;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Renders machine items with the icon selected from their NBT. Vanilla's block-item path asks the block for an icon
 * by metadata only, so it cannot see the upgraded flag.
 */
@SideOnly(Side.CLIENT)
public class RenderMachineItem implements IItemRenderer {

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type != ItemRenderType.FIRST_PERSON_MAP;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        if (type == ItemRenderType.INVENTORY) {
            return helper == ItemRendererHelper.INVENTORY_BLOCK;
        }
        if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            return helper == ItemRendererHelper.EQUIPPED_BLOCK;
        }
        if (type == ItemRenderType.ENTITY) {
            return helper == ItemRendererHelper.BLOCK_3D || helper == ItemRendererHelper.ENTITY_ROTATION;
        }
        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Block block = Block.getBlockFromItem(item.getItem());
        if (!(block instanceof BlockMachine) || data.length == 0 || !(data[0] instanceof RenderBlocks)) {
            return;
        }

        RenderBlocks renderBlocks = (RenderBlocks) data[0];
        IIcon previous = renderBlocks.overrideBlockTexture;
        renderBlocks.overrideBlockTexture = ((BlockMachine) block).getIconForItem(item);
        renderBlocks.renderBlockAsItem(block, item.getItemDamage(), 1.0F);
        renderBlocks.overrideBlockTexture = previous;
    }
}
