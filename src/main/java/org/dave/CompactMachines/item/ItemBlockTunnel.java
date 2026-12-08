package org.dave.CompactMachines.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.dave.CompactMachines.machines.tools.TunnelTools;

/** The craftable tunnel item. It converts a room wall instead of placing a free-standing block. */
public class ItemBlockTunnel extends ItemBlock {

    public ItemBlockTunnel(Block block) {
        super(block);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int face,
        float hitX, float hitY, float hitZ) {
        return TunnelTools.placeTunnel(stack, player, world, x, y, z);
    }
}
