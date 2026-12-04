package org.dave.CompactMachines.integration.item;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import cofh.api.transport.IItemDuct;

/**
 * Optional bridge for Thermal Dynamics item ducts. Kept in its own class so the core item storage can load when CoFH
 * is absent.
 */
public final class ItemDuctIntegration {

    private ItemDuctIntegration() {}

    public static ItemStack insert(TileEntity tileEntity, ForgeDirection from, ItemStack stack) {
        if (tileEntity instanceof IItemDuct) {
            return ((IItemDuct) tileEntity).insertItem(from, stack);
        }
        return stack;
    }
}
