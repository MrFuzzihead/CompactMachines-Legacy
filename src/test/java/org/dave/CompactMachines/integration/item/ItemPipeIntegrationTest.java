package org.dave.CompactMachines.integration.item;

import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import buildcraft.api.transport.IPipeTile;

public class ItemPipeIntegrationTest {

    @Test
    public void anItemPipeIsAOneSlotInsertionTarget() {
        TileEntity tile = Mockito.mock(
            TileEntity.class,
            Mockito.withSettings()
                .extraInterfaces(IPipeTile.class));
        IPipeTile pipe = (IPipeTile) tile;
        ForgeDirection from = ForgeDirection.SOUTH;
        Mockito.when(pipe.getPipeType())
            .thenReturn(IPipeTile.PipeType.ITEM);
        Mockito.when(pipe.canInjectItems(from))
            .thenReturn(true);
        Mockito
            .when(pipe.injectItem(Mockito.any(ItemStack.class), Mockito.eq(true), Mockito.eq(from), Mockito.isNull()))
            .thenReturn(3);

        IInventory inventory = ItemPipeIntegration.asInventory(tile, from);
        Assert.assertNotNull(inventory);
        Assert.assertEquals(1, inventory.getSizeInventory());
        Assert.assertNull(inventory.getStackInSlot(0));
        Assert.assertTrue(inventory.isItemValidForSlot(0, new ItemStack(Items.apple)));

        inventory.setInventorySlotContents(0, new ItemStack(Items.apple, 3));

        Mockito.verify(pipe)
            .injectItem(Mockito.any(ItemStack.class), Mockito.eq(true), Mockito.eq(from), Mockito.isNull());
    }

    @Test
    public void aNonItemPipeIsNotAnInventoryEndpoint() {
        TileEntity tile = Mockito.mock(
            TileEntity.class,
            Mockito.withSettings()
                .extraInterfaces(IPipeTile.class));
        IPipeTile pipe = (IPipeTile) tile;
        Mockito.when(pipe.getPipeType())
            .thenReturn(IPipeTile.PipeType.FLUID);

        Assert.assertNull(ItemPipeIntegration.asInventory(tile, ForgeDirection.NORTH));
    }
}
