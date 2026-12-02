package org.dave.CompactMachines.utility;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.Assert;
import org.junit.Test;

/**
 * Covers the typed NBT accessors used by the item and tile-entity code.
 */
public class NBTHelperTest {

    private static ItemStack newStack() {
        return new ItemStack(new Item());
    }

    @Test
    public void aFreshStackHasNoTag() {
        ItemStack stack = newStack();

        Assert.assertFalse(NBTHelper.hasTag(stack, "anything"));
        Assert.assertTrue(
            NBTHelper.getString(stack, "name")
                .isEmpty());
        Assert.assertEquals(0L, NBTHelper.getLong(stack, "long"));
        Assert.assertNotNull("reading a missing key must initialise the compound", stack.stackTagCompound);
    }

    @Test
    public void everyTypedSetterRoundTrips() {
        ItemStack stack = newStack();

        NBTHelper.setString(stack, "string", "value");
        NBTHelper.setBoolean(stack, "boolean", true);
        NBTHelper.setByte(stack, "byte", (byte) 7);
        NBTHelper.setShort(stack, "short", (short) 300);
        NBTHelper.setInteger(stack, "int", 123456);
        NBTHelper.setLong(stack, "long", 9876543210L);
        NBTHelper.setFloat(stack, "float", 1.5F);
        NBTHelper.setDouble(stack, "double", 2.25D);

        Assert.assertEquals("value", NBTHelper.getString(stack, "string"));
        Assert.assertTrue(NBTHelper.getBoolean(stack, "boolean"));
        Assert.assertEquals((byte) 7, NBTHelper.getByte(stack, "byte"));
        Assert.assertEquals((short) 300, NBTHelper.getShort(stack, "short"));
        Assert.assertEquals(123456, NBTHelper.getInt(stack, "int"));
        Assert.assertEquals(9876543210L, NBTHelper.getLong(stack, "long"));
        Assert.assertEquals(1.5F, NBTHelper.getFloat(stack, "float"), 0.0F);
        Assert.assertEquals(2.25D, NBTHelper.getDouble(stack, "double"), 0.0D);
    }

    @Test
    public void hasTagReflectsTheCompoundContent() {
        ItemStack stack = newStack();

        NBTHelper.setString(stack, "owner", "someone");

        Assert.assertTrue(NBTHelper.hasTag(stack, "owner"));
        Assert.assertFalse(NBTHelper.hasTag(stack, "missing"));
        Assert.assertFalse("a null stack never has a tag", NBTHelper.hasTag(null, "owner"));
    }

    @Test
    public void removeTagOnlyRemovesTheRequestedKey() {
        ItemStack stack = newStack();
        NBTHelper.setString(stack, "keep", "yes");
        NBTHelper.setString(stack, "remove", "yes");

        NBTHelper.removeTag(stack, "remove");

        Assert.assertTrue(NBTHelper.hasTag(stack, "keep"));
        Assert.assertFalse(NBTHelper.hasTag(stack, "remove"));
    }

    @Test
    public void removeTagOnAStackWithoutACompoundIsSafe() {
        ItemStack stack = newStack();

        NBTHelper.removeTag(stack, "missing");

        Assert.assertNull(stack.stackTagCompound);
    }

    @Test
    public void readingATypedDefaultDoesNotClobberAnExistingValue() {
        ItemStack stack = newStack();
        NBTHelper.setInteger(stack, "count", 9);

        Assert.assertEquals(9, NBTHelper.getInt(stack, "count"));
        Assert.assertEquals(9, NBTHelper.getInt(stack, "count"));
        Assert.assertEquals(9, stack.stackTagCompound.getInteger("count"));
    }

    @Test
    public void tagsAreIndependentPerStack() {
        ItemStack first = newStack();
        ItemStack second = newStack();

        NBTHelper.setString(first, "name", "first");

        Assert.assertTrue(NBTHelper.hasTag(first, "name"));
        Assert.assertFalse(NBTHelper.hasTag(second, "name"));
        Assert.assertNotNull(NBTHelper.getString(second, "name"));
        Assert.assertTrue(second.stackTagCompound instanceof NBTTagCompound);
    }
}
