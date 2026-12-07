package org.dave.CompactMachines.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ICrafting;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidTankInfo;

import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.junit.Test;
import org.mockito.Mockito;

public class ContainerSyncTest {

    @Test
    public void machineWithNullTankInfoDoesNotCrashOnOpen() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        Mockito.when(machine.getTankInfo(Mockito.any(ForgeDirection.class)))
            .thenReturn(null);

        ContainerMachine container = new ContainerMachine(
            new InventoryPlayer(Mockito.mock(EntityPlayer.class)),
            machine);
        ICrafting crafter = Mockito.mock(ICrafting.class);
        container.addCraftingToCrafters(crafter);
        container.detectAndSendChanges();
    }

    @Test
    public void machineEnergyProgressIsOnlySentWhenItChanges() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        Mockito.when(machine.getTankInfo(Mockito.any(ForgeDirection.class)))
            .thenReturn(new FluidTankInfo[0]);
        Mockito.when(machine.getEnergyStored(Mockito.any(ForgeDirection.class)))
            .thenReturn(100);

        ContainerMachine container = new ContainerMachine(
            new InventoryPlayer(Mockito.mock(EntityPlayer.class)),
            machine);
        ICrafting crafter = Mockito.mock(ICrafting.class);
        container.addCraftingToCrafters(crafter);
        container.detectAndSendChanges();
        container.detectAndSendChanges();

        Mockito.verify(crafter, Mockito.times(1))
            .sendProgressBarUpdate(container, 60, 100);
    }

}
