package org.dave.CompactMachines.tileentity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.reference.Names;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Covers the base tile-entity payload that every Compact Machines tile entity writes to the world save.
 */
public class TileEntityCMTest {

    @BeforeClass
    public static void registerTestTileEntity() {
        // TileEntity.writeToNBT refuses to run for a class that has no registry mapping. The game registers the real
        // tile entities in CommonProxy; the unit test only needs the mapping table populated.
        TileEntity.addMapping(TileEntityCM.class, "compactmachines:test_tile");
    }

    @Test
    public void aNewTileEntityHasTheDocumentedDefaults() {
        TileEntityCM tile = new TileEntityCM();

        Assert.assertEquals(ForgeDirection.SOUTH, tile.getOrientation());
        Assert.assertEquals(0, tile.getState());
        Assert.assertFalse(tile.hasCustomName());
        Assert.assertFalse(tile.hasOwner());
    }

    @Test
    public void orientationAndStateRoundTrip() {
        TileEntityCM tile = new TileEntityCM();
        tile.setOrientation(ForgeDirection.EAST);
        tile.setState((byte) 3);

        NBTTagCompound tag = new NBTTagCompound();
        tile.writeToNBT(tag);

        TileEntityCM restored = new TileEntityCM();
        restored.readFromNBT(tag);

        Assert.assertEquals(ForgeDirection.EAST, restored.getOrientation());
        Assert.assertEquals(3, restored.getState());
    }

    @Test
    public void aCustomNameRoundTripsOnlyWhenSet() {
        TileEntityCM tile = new TileEntityCM();
        tile.setCustomName("storage room");

        NBTTagCompound tag = new NBTTagCompound();
        tile.writeToNBT(tag);

        Assert.assertTrue(tile.hasCustomName());
        Assert.assertEquals("storage room", tag.getString(Names.NBT.CUSTOM_NAME));

        TileEntityCM restored = new TileEntityCM();
        restored.readFromNBT(tag);
        Assert.assertEquals("storage room", restored.getCustomName());
        Assert.assertTrue(restored.hasCustomName());
    }

    @Test
    public void anOwnerRoundTripsOnlyWhenSet() {
        TileEntityCM tile = new TileEntityCM();
        tile.setOwner("someone");

        NBTTagCompound tag = new NBTTagCompound();
        tile.writeToNBT(tag);

        Assert.assertTrue(tile.hasOwner());
        Assert.assertEquals("someone", tag.getString(Names.NBT.OWNER));

        TileEntityCM restored = new TileEntityCM();
        restored.readFromNBT(tag);
        Assert.assertEquals("someone", restored.getOwner());
        Assert.assertTrue(restored.hasOwner());
    }

    @Test
    public void readingAPartialTagKeepsTheDefaults() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte(Names.NBT.STATE, (byte) 2);

        TileEntityCM tile = new TileEntityCM();
        tile.readFromNBT(tag);

        Assert.assertEquals(2, tile.getState());
        Assert.assertEquals(ForgeDirection.SOUTH, tile.getOrientation());
        Assert.assertFalse(tile.hasCustomName());
        Assert.assertFalse(tile.hasOwner());
    }
}
