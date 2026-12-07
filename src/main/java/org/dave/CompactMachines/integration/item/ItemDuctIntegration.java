package org.dave.CompactMachines.integration.item;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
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

    /**
     * Presents a duct as a one-slot insertion target. Ducts have no extraction API, so reads are intentionally empty;
     * the duct's own grid pulls from the inventory on the other side of the tunnel and inserts here.
     */
    public static IInventory asInventory(TileEntity tileEntity, ForgeDirection from) {
        return tileEntity instanceof IItemDuct ? new DuctInventory(tileEntity, from) : null;
    }

    private static final class DuctInventory implements IInventory {

        private final TileEntity duct;
        private final ForgeDirection from;

        private DuctInventory(TileEntity duct, ForgeDirection from) {
            this.duct = duct;
            this.from = from;
        }

        @Override
        public int getSizeInventory() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return null;
        }

        @Override
        public ItemStack decrStackSize(int slot, int amount) {
            return null;
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int slot) {
            return null;
        }

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack) {
            if (stack == null || stack.stackSize <= 0) {
                return;
            }

            ItemStack remainder = insert(duct, from, stack.copy());
            if (remainder != null && remainder.stackSize > 0 && duct.getWorldObj() != null) {
                EntityItem item = new EntityItem(
                    duct.getWorldObj(),
                    duct.xCoord + 0.5D,
                    duct.yCoord + 0.5D,
                    duct.zCoord + 0.5D,
                    remainder);
                item.delayBeforeCanPickup = 10;
                duct.getWorldObj()
                    .spawnEntityInWorld(item);
            }
        }

        @Override
        public String getInventoryName() {
            return "cm-item-duct";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return false;
        }

        @Override
        public int getInventoryStackLimit() {
            return 64;
        }

        @Override
        public void markDirty() {}

        @Override
        public boolean isUseableByPlayer(EntityPlayer player) {
            return false;
        }

        @Override
        public void openInventory() {}

        @Override
        public void closeInventory() {}

        @Override
        public boolean isItemValidForSlot(int slot, ItemStack stack) {
            return true;
        }
    }
}
