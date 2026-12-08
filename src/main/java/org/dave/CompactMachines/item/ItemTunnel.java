package org.dave.CompactMachines.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.dave.CompactMachines.machines.tools.TunnelTools;
import org.dave.CompactMachines.reference.Names;

/** The craftable tunnel item. It converts a room wall instead of placing a free-standing block. */
public class ItemTunnel extends ItemCM {

    public ItemTunnel() {
        super();
        this.setUnlocalizedName(Names.Items.TUNNEL);
        this.setMaxStackSize(64);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int face,
        float hitX, float hitY, float hitZ) {
        return TunnelTools.placeTunnel(stack, player, world, x, y, z);
    }
}
