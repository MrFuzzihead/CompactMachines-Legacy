package org.dave.CompactMachines.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;

import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

public class ContainerSyncTest {

    @Test
    public void machineGuiContainsOnlyThePlayerInventory() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        ContainerMachine container = new ContainerMachine(
            new InventoryPlayer(Mockito.mock(EntityPlayer.class)),
            machine);

        Assert.assertEquals(36, container.inventorySlots.size());
    }
}
