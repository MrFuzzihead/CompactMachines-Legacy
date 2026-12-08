package org.dave.CompactMachines.integration.item;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import buildcraft.api.transport.IPipeTile;

/**
 * Optional bridge for BuildCraft item pipes. Pipes are not inventories; {@link IPipeTile} exposes an injection API.
 */
public final class ItemPipeIntegration {

    private ItemPipeIntegration() {}

    public static IInventory asInventory(TileEntity tileEntity, ForgeDirection from) {
        if (!(tileEntity instanceof IPipeTile)) {
            return null;
        }

        IPipeTile pipe = (IPipeTile) tileEntity;
        if (pipe.getPipeType() != IPipeTile.PipeType.ITEM) {
            return null;
        }
        return new PipeInventory(tileEntity, pipe, from);
    }

    private static final class PipeInventory implements IInventory {

        private final TileEntity pipeTile;
        private final IPipeTile pipe;
        private final ForgeDirection from;

        private PipeInventory(TileEntity pipeTile, IPipeTile pipe, ForgeDirection from) {
            this.pipeTile = pipeTile;
            this.pipe = pipe;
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

            ItemStack offered = stack.copy();
            int accepted = pipe.injectItem(offered, true, from, null);
            if (accepted < stack.stackSize && pipeTile.getWorldObj() != null) {
                ItemStack remainder = stack.copy();
                remainder.stackSize = stack.stackSize - Math.max(0, accepted);
                if (remainder.stackSize > 0) {
                    EntityItem item = new EntityItem(
                        pipeTile.getWorldObj(),
                        pipeTile.xCoord + 0.5D,
                        pipeTile.yCoord + 0.5D,
                        pipeTile.zCoord + 0.5D,
                        remainder);
                    item.delayBeforeCanPickup = 10;
                    pipeTile.getWorldObj()
                        .spawnEntityInWorld(item);
                }
            }
        }

        @Override
        public String getInventoryName() {
            return "cm-item-pipe";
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
            return pipe.canInjectItems(from);
        }
    }
}
