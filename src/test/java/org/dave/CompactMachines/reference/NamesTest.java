package org.dave.CompactMachines.reference;

import org.junit.Assert;
import org.junit.Test;

/**
 * The registry names and NBT keys are a compatibility surface: saved worlds and item stacks refer to them by string.
 */
public class NamesTest {

    @Test
    public void itemNamesAreStable() {
        Assert.assertEquals("psd", Names.Items.PSD);
        Assert.assertEquals("shrinker", Names.Items.SHRINKER);
        Assert.assertEquals("enlarger", Names.Items.ENLARGER);
        Assert.assertEquals("interfaceitem", Names.Items.INTERFACEITEM);
        Assert.assertEquals("quantumentangler", Names.Items.QUANTUMENTANGLER);
    }

    @Test
    public void blockNamesAreStable() {
        Assert.assertEquals("machine", Names.Blocks.MACHINE);
        Assert.assertEquals("interface", Names.Blocks.INTERFACE);
        Assert.assertEquals("interfacecreative", Names.Blocks.INTERFACE_CREATIVE);
        Assert.assertEquals("innerwall", Names.Blocks.INNERWALL);
        Assert.assertEquals("resizingcube", Names.Blocks.RESIZINGCUBE);
    }

    @Test
    public void nbtKeysAreStable() {
        Assert.assertEquals("teDirection", Names.NBT.DIRECTION);
        Assert.assertEquals("teState", Names.NBT.STATE);
        Assert.assertEquals("owner", Names.NBT.OWNER);
        Assert.assertEquals("OwnerUUIDmost", Names.NBT.OWNER_UUID_MOST_SIG);
        Assert.assertEquals("OwnerUUIDleast", Names.NBT.OWNER_UUID_LEAST_SIG);
        Assert.assertEquals("UUIDmost", Names.NBT.UUID_MOST_SIG);
        Assert.assertEquals("UUIDleast", Names.NBT.UUID_LEAST_SIG);
    }

    @Test
    public void containerNamesIncludeTheBlockName() {
        Assert.assertEquals("container.cm:machine", Names.Containers.MACHINE);
        Assert.assertEquals("container.cm:interface", Names.Containers.INTERFACE);
        Assert.assertEquals("container.inventory", Names.Containers.VANILLA_INVENTORY);
    }
}
