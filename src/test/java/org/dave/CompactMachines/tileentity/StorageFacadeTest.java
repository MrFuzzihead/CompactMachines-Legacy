package org.dave.CompactMachines.tileentity;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.dave.CompactMachines.integration.fluid.FluidSharedStorage;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.integration.redstoneflux.FluxSharedStorage;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

public class StorageFacadeTest {

    @Test
    public void machineFacadeForwardsItemInventoryOperations() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        machine.coords = 0;
        ItemSharedStorage storage = Mockito.mock(ItemSharedStorage.class);
        ItemStack stack = new ItemStack(new Item(), 4);
        Mockito.when(machine.getStorage(0))
            .thenReturn(storage);
        Mockito.when(storage.getStackInSlot(0))
            .thenReturn(stack);

        MachineStorageFacade facade = new MachineStorageFacade(machine);
        Assert.assertSame(stack, facade.getStackInSlot(0));
        facade.setInventorySlotContents(0, stack);

        Mockito.verify(storage)
            .setAutoHoppingToInside(true);
        Mockito.verify(storage)
            .setDirty();
        Mockito.verify(storage)
            .setInventorySlotContents(0, stack);
    }

    @Test
    public void machineFacadeForwardsFluidAndEnergyOperations() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        machine.coords = 0;
        FluidSharedStorage fluid = Mockito.mock(FluidSharedStorage.class);
        FluxSharedStorage flux = Mockito.mock(FluxSharedStorage.class);
        Mockito.when(machine.getStorageFluid(0))
            .thenReturn(fluid);
        Mockito.when(machine.getStorageFlux(0))
            .thenReturn(flux);
        FluidStack resource = Mockito.mock(FluidStack.class);
        Mockito.when(fluid.fill(ForgeDirection.DOWN, resource, true))
            .thenReturn(100);
        Mockito.when(flux.receiveEnergy(100, false))
            .thenReturn(50);

        MachineStorageFacade facade = new MachineStorageFacade(machine);

        Assert.assertEquals(100, facade.fill(ForgeDirection.DOWN, resource, true));
        Assert.assertEquals(50, facade.receiveEnergy(ForgeDirection.DOWN, 100, false));
        Mockito.verify(flux)
            .setDirty();
    }

    @Test
    public void interfaceFacadeForwardsInventoryAndEnergyOperations() {
        TileEntityInterface machine = Mockito.mock(TileEntityInterface.class);
        Mockito.when(machine.hasRoom())
            .thenReturn(true);
        ItemSharedStorage items = Mockito.mock(ItemSharedStorage.class);
        FluxSharedStorage flux = Mockito.mock(FluxSharedStorage.class);
        Mockito.when(machine.getStorageItem())
            .thenReturn(items);
        Mockito.when(machine.getStorageFlux())
            .thenReturn(flux);
        Mockito.when(items.getStackInSlot(0))
            .thenReturn(new ItemStack(new Item(), 2));
        Mockito.when(flux.receiveEnergy(25, true))
            .thenReturn(25);

        InterfaceStorageFacade facade = new InterfaceStorageFacade(machine);

        Assert.assertEquals(2, facade.getStackInSlot(0).stackSize);
        Assert.assertEquals(25, facade.receiveEnergy(ForgeDirection.UNKNOWN, 25, true));
        Mockito.verify(flux, Mockito.never())
            .setDirty();
    }
}
