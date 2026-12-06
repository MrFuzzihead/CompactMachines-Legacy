package org.dave.CompactMachines.tileentity;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.integration.fluid.FluidSharedStorage;
import org.dave.CompactMachines.integration.gas.GasSharedStorage;
import org.dave.CompactMachines.integration.ic2.EUStorageAccess;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.integration.redstoneflux.FluxStorageAccess;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;

/**
 * Storage-facing implementation for {@link TileEntityInterface}.
 */
public final class InterfaceStorageFacade {

    private final TileEntityInterface machine;

    public InterfaceStorageFacade(TileEntityInterface machine) {
        this.machine = machine;
    }

    public int getSizeInventory() {
        ItemSharedStorage storage = machine.getStorageItem();
        return storage == null ? 0 : storage.getSizeInventory();
    }

    public ItemStack getStackInSlot(int slot) {
        ItemSharedStorage storage = machine.getStorageItem();
        return storage == null ? null : storage.getStackInSlot(slot);
    }

    public ItemStack decrStackSize(int slot, int amount) {
        ItemSharedStorage storage = machine.getStorageItem();
        return storage == null ? null : storage.decrStackSize(slot, amount);
    }

    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemSharedStorage storage = machine.getStorageItem();
        return storage == null ? null : storage.getStackInSlotOnClosing(slot);
    }

    public void setInventorySlotContents(int slot, ItemStack stack) {
        ItemSharedStorage storage = machine.getStorageItem();
        if (storage == null) {
            return;
        }

        storage.setAutoHoppingToInside(false);
        storage.setDirty();
        storage.setInventorySlotContents(slot, stack);
    }

    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return machine.hasRoom();
    }

    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (!machine.hasRoom() || resource == null) {
            return 0;
        }

        FluidSharedStorage storage = machine.getStorageFluid();
        if (storage == null) {
            return 0;
        }

        if (doFill) {
            storage.setAutoHoppingToInside(false);
            storage.setDirty();
        }
        return storage.fill(from, resource, doFill);
    }

    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        FluidSharedStorage storage = machine.getStorageFluid();
        return storage == null ? null : storage.drain(from, maxDrain, doDrain);
    }

    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        FluidSharedStorage storage = machine.getStorageFluid();
        return storage == null ? null : storage.drain(from, resource, doDrain);
    }

    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        FluidSharedStorage storage = machine.getStorageFluid();
        return storage != null && storage.canDrain(from, fluid);
    }

    public boolean canFill(ForgeDirection from, Fluid fluid) {
        FluidSharedStorage storage = machine.getStorageFluid();
        return storage != null && storage.canFill(from, fluid);
    }

    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        FluidSharedStorage storage = machine.getStorageFluid();
        return storage == null ? new FluidTankInfo[0] : storage.getTankInfo(from);
    }

    public FluidStack getFluid() {
        FluidSharedStorage storage = machine.getStorageFluid();
        return storage == null ? null : storage.getFluid();
    }

    public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        if (!ConfigurationHandler.enableIntegrationMekanism || stack == null || stack.amount <= 0) {
            return 0;
        }

        GasSharedStorage storage = machine.getStorageGas();
        if (storage == null) {
            return 0;
        }

        int received = storage.receiveGas(from, stack, doTransfer);
        if (doTransfer && received > 0) {
            storage.setAutoHoppingToInside(false);
            storage.setDirty();
        }
        return received;
    }

    public GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
        GasSharedStorage storage = machine.getStorageGas();
        return storage == null ? null : storage.drawGas(from, amount, doTransfer);
    }

    public boolean canReceiveGas(ForgeDirection from, Gas type) {
        GasSharedStorage storage = machine.getStorageGas();
        return storage != null && storage.canReceiveGas(from, type);
    }

    public boolean canDrawGas(ForgeDirection from, Gas type) {
        GasSharedStorage storage = machine.getStorageGas();
        return storage != null && storage.canDrawGas(from, type);
    }

    public GasStack getGasContents() {
        GasSharedStorage storage = machine.getStorageGas();
        return storage == null ? null : storage.getGasContents();
    }

    public boolean canTubeConnect() {
        return machine.hasRoom() && ConfigurationHandler.enableIntegrationMekanism;
    }

    public boolean canConnectEnergy() {
        return machine.hasRoom();
    }

    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        if (!machine.hasRoom()) {
            return 0;
        }

        FluxStorageAccess storage = machine.getStorageFlux();
        if (storage == null) {
            return 0;
        }

        if (!simulate && maxReceive > 0) {
            storage.setAutoHoppingToInside(false);
            storage.setDirty();
        }
        return storage.receiveEnergy(maxReceive, simulate);
    }

    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        FluxStorageAccess storage = machine.getStorageFlux();
        return storage == null ? 0 : storage.extractEnergy(maxExtract, simulate);
    }

    public int getEnergyStored(ForgeDirection from) {
        FluxStorageAccess storage = machine.getStorageFlux();
        return storage == null ? 0 : storage.getEnergyStored();
    }

    public int getMaxEnergyStored(ForgeDirection from) {
        FluxStorageAccess storage = machine.getStorageFlux();
        return storage == null ? 0 : storage.getMaxEnergyStored();
    }

    public int getHoppingMode(ForgeDirection from) {
        FluxStorageAccess flux = machine.getStorageFlux();
        if (flux != null) {
            return flux.getHoppingMode();
        }

        EUStorageAccess eu = machine.getStorageEU();
        return eu == null ? 0 : eu.getHoppingMode();
    }
}
