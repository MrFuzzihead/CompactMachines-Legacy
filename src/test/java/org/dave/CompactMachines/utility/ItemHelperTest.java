package org.dave.CompactMachines.utility;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.dave.CompactMachines.reference.Names;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

/**
 * Covers item comparison, owner metadata and the inventory helpers. The helpers are shared by the machine, interface
 * and fluid code, so a regression here would affect every integration at once.
 */
public class ItemHelperTest {

    @Test
    public void equalStacksCompareEqual() {
        Item item = new Item();
        ItemStack first = new ItemStack(item, 4, 2);
        ItemStack second = new ItemStack(item, 4, 2);

        Assert.assertTrue(ItemHelper.equals(first, second));
        Assert.assertEquals(0, ItemHelper.compare(first, second));
    }

    @Test
    public void aDifferentStackSizeIsNotEqual() {
        Item item = new Item();
        ItemStack first = new ItemStack(item, 4, 2);
        ItemStack second = new ItemStack(item, 3, 2);

        Assert.assertFalse(ItemHelper.equals(first, second));
        Assert.assertNotEquals(0, ItemHelper.compare(first, second));
    }

    @Test
    public void equalsIgnoreStackSizeIgnoresTheCountButNotTheDamage() {
        Item item = new Item();
        ItemStack first = new ItemStack(item, 4, 2);
        ItemStack second = new ItemStack(item, 1, 2);
        ItemStack third = new ItemStack(item, 4, 3);

        Assert.assertTrue(ItemHelper.equalsIgnoreStackSize(first, second));
        Assert.assertFalse(ItemHelper.equalsIgnoreStackSize(first, third));
    }

    @Test
    public void nullStacksSortToTheEnd() {
        ItemStack stack = new ItemStack(new Item(), 1);

        Assert.assertEquals(0, ItemHelper.compare(null, null));
        Assert.assertEquals(-1, ItemHelper.compare(stack, null));
        Assert.assertEquals(1, ItemHelper.compare(null, stack));
        Assert.assertTrue(ItemHelper.equals(null, null));
        Assert.assertFalse(ItemHelper.equals(stack, null));
    }

    @Test
    public void toStringDescribesTheStack() {
        ItemStack stack = new ItemStack(new Item(), 3, 4);

        String description = ItemHelper.toString(stack);

        Assert.assertTrue(description.startsWith("3xitemStack["));
        Assert.assertTrue(description.endsWith("@4]"));
        Assert.assertEquals("null", ItemHelper.toString(null));
    }

    @Test
    public void aFreshStackHasNoOwner() {
        Assert.assertFalse(ItemHelper.hasOwner(new ItemStack(new Item())));
        Assert.assertNull(ItemHelper.getOwnerUUID(new ItemStack(new Item())));
    }

    @Test
    public void setOwnerStoresTheNameAndBothUuidHalves() {
        ItemStack stack = new ItemStack(new Item());
        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        UUID uuid = new UUID(0x0123456789ABCDEFL, 0x0FEDCBA987654321L);
        Mockito.when(player.getDisplayName())
            .thenReturn("Player");
        Mockito.when(player.getUniqueID())
            .thenReturn(uuid);

        ItemHelper.setOwner(stack, player);

        Assert.assertTrue(ItemHelper.hasOwner(stack));
        Assert.assertEquals("Player", ItemHelper.getOwnerName(stack));
        Assert.assertEquals(uuid, ItemHelper.getOwnerUUID(stack));
        Assert.assertEquals(uuid.getMostSignificantBits(), NBTHelper.getLong(stack, Names.NBT.OWNER_UUID_MOST_SIG));
        Assert.assertEquals(uuid.getLeastSignificantBits(), NBTHelper.getLong(stack, Names.NBT.OWNER_UUID_LEAST_SIG));
    }

    @Test
    public void anOwnerNameWithoutUuidStillCountsAsOwned() {
        ItemStack stack = new ItemStack(new Item());
        NBTHelper.setString(stack, Names.NBT.OWNER, "Legacy owner");

        Assert.assertTrue(ItemHelper.hasOwner(stack));
        Assert.assertEquals("Legacy owner", ItemHelper.getOwnerName(stack));
        Assert.assertNull(ItemHelper.getOwnerUUID(stack));
    }

    @Test
    public void itemStacksAreWrittenWithSlotAndQuantity() {
        Item item = new Item();
        ItemStack[] items = new ItemStack[] { null, new ItemStack(item, 5), null, new ItemStack(item, 7, 2) };

        NBTTagList list = ItemHelper.writeItemStacksToTag(items, 1024);

        Assert.assertEquals(2, list.tagCount());
        NBTTagCompound first = list.getCompoundTagAt(0);
        Assert.assertEquals(1, first.getShort("Slot"));
        Assert.assertEquals(5, first.getInteger("Quantity"));

        NBTTagCompound second = list.getCompoundTagAt(1);
        Assert.assertEquals(3, second.getShort("Slot"));
        Assert.assertEquals(7, second.getInteger("Quantity"));
        Assert.assertEquals(2, second.getShort("Damage"));
    }

    @Test
    public void smallQuantityLimitsUseAShort() {
        ItemStack[] items = new ItemStack[] { new ItemStack(new Item(), 5) };

        NBTTagList list = ItemHelper.writeItemStacksToTag(items, 128);

        Assert.assertEquals(1, list.tagCount());
        Assert.assertEquals(
            5,
            list.getCompoundTagAt(0)
                .getShort("Quantity"));
    }

    @Test
    public void decrStackSizeSplitsAStackAndMarksTheInventoryDirty() {
        IInventory inventory = Mockito.mock(IInventory.class);
        ItemStack stack = new ItemStack(new Item(), 5);
        Mockito.when(inventory.getStackInSlot(0))
            .thenReturn(stack);

        ItemStack removed = ItemHelper.decrStackSize(inventory, 0, 2);

        Assert.assertNotNull(removed);
        Assert.assertEquals(2, removed.stackSize);
        Assert.assertEquals(3, stack.stackSize);
        Mockito.verify(inventory)
            .markDirty();
        Mockito.verify(inventory, Mockito.never())
            .setInventorySlotContents(0, null);
    }

    @Test
    public void decrStackSizeClearsTheSlotWhenTheWholeStackIsRemoved() {
        IInventory inventory = Mockito.mock(IInventory.class);
        ItemStack stack = new ItemStack(new Item(), 2);
        Mockito.when(inventory.getStackInSlot(0))
            .thenReturn(stack);

        ItemStack removed = ItemHelper.decrStackSize(inventory, 0, 2);

        Assert.assertSame(stack, removed);
        Mockito.verify(inventory)
            .setInventorySlotContents(0, null);
        Mockito.verify(inventory)
            .markDirty();
    }

    @Test
    public void decrStackSizeOnAnEmptySlotDoesNothing() {
        IInventory inventory = Mockito.mock(IInventory.class);
        Mockito.when(inventory.getStackInSlot(0))
            .thenReturn(null);

        Assert.assertNull(ItemHelper.decrStackSize(inventory, 0, 1));
        Mockito.verify(inventory, Mockito.never())
            .markDirty();
    }

    @Test
    public void consumeItemLeavesAContainerItemBehind() {
        IInventory inventory = Mockito.mock(IInventory.class);
        ItemStack stack = new ItemStack(new ContainerItem(), 1);
        Mockito.when(inventory.getStackInSlot(0))
            .thenReturn(stack);

        ItemHelper.consumeItem(inventory, 0);

        Mockito.verify(inventory)
            .setInventorySlotContents(0, ContainerItem.CONTAINER);
        Mockito.verify(inventory, Mockito.never())
            .decrStackSize(0, 1);
    }

    @Test
    public void consumeItemShrinksAPlainItem() {
        IInventory inventory = Mockito.mock(IInventory.class);
        Mockito.when(inventory.getStackInSlot(0))
            .thenReturn(new ItemStack(new Item(), 1));

        ItemHelper.consumeItem(inventory, 0);

        Mockito.verify(inventory)
            .decrStackSize(0, 1);
    }

    @Test
    public void readItemStacksSkipsOutOfRangeAndNullEntries() {
        ItemStack[] items = new ItemStack[1];
        NBTTagList list = new NBTTagList();

        NBTTagCompound outOfRange = new ItemStack(new Item(), 1).writeToNBT(new NBTTagCompound());
        outOfRange.setShort("Slot", (short) 99);
        list.appendTag(outOfRange);

        NBTTagCompound nullEntry = new NBTTagCompound();
        nullEntry.setShort("Slot", (short) 0);
        list.appendTag(nullEntry);

        ItemHelper.readItemStacksFromTag(items, list);

        Assert.assertNull(items[0]);
    }

    /** A minimal item with a container item, so the inventory helper can be tested without a mod registry. */
    private static final class ContainerItem extends Item {

        private static final ItemStack CONTAINER = new ItemStack(new Item(), 1);

        @Override
        public boolean hasContainerItem(ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack getContainerItem(ItemStack itemStack) {
            return CONTAINER;
        }
    }
}
