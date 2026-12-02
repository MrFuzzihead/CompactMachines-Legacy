package org.dave.CompactMachines.integration.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;

import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.junit.Assert;
import org.junit.Test;

public class ItemSharedStorageTest {

    private static final class TestInventory extends TileEntity implements IInventory {

        private ItemStack stack;
        private final int limit;

        private TestInventory(ItemStack stack, int limit) {
            this.stack = stack;
            this.limit = limit;
        }

        @Override
        public int getSizeInventory() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return stack;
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
            this.stack = stack;
        }

        @Override
        public String getInventoryName() {
            return "test";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return false;
        }

        @Override
        public int getInventoryStackLimit() {
            return limit;
        }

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

    private static SharedStorageHandler handler() {
        return new SharedStorageHandler(true);
    }

    @Test
    public void aFullTargetStackStillAcceptsAPartialSourceStack() {
        ItemSharedStorage storage = new ItemSharedStorage(handler(), 0, 0);
        Item item = new Item();
        ItemStack source = new ItemStack(item, 64);
        ItemStack target = new ItemStack(item, 4);
        storage.setInventorySlotContents(0, source);
        TestInventory inventory = new TestInventory(target, 16);

        storage.hopToTileEntity(inventory, false);

        Assert.assertEquals(16, inventory.getStackInSlot(0).stackSize);
        Assert.assertEquals(52, storage.getStackInSlot(0).stackSize);
    }

    @Test
    public void differentNbtIsNeverMerged() {
        ItemSharedStorage storage = new ItemSharedStorage(handler(), 0, 0);
        Item item = new Item();
        ItemStack source = new ItemStack(item, 8);
        ItemStack target = new ItemStack(item, 8);
        NBTTagCompound sourceTag = new NBTTagCompound();
        sourceTag.setString("variant", "source");
        NBTTagCompound targetTag = new NBTTagCompound();
        targetTag.setString("variant", "target");
        source.setTagCompound(sourceTag);
        target.setTagCompound(targetTag);
        storage.setInventorySlotContents(0, source);
        TestInventory inventory = new TestInventory(target, 64);

        storage.hopToTileEntity(inventory, false);

        Assert.assertEquals(8, inventory.getStackInSlot(0).stackSize);
        Assert.assertEquals(8, storage.getStackInSlot(0).stackSize);
    }

    @Test
    public void aZeroSavedSizeIsClampedToAtLeastOneSlot() {
        ItemSharedStorage storage = new ItemSharedStorage(handler(), 0, 0);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("size", (byte) 0);
        tag.setTag("Items", new NBTTagList());

        storage.loadFromTag(tag);

        Assert.assertEquals(1, storage.getSizeInventory());
        Assert.assertNull(storage.getStackInSlot(0));
    }
}
