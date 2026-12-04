package org.dave.CompactMachines.tileentity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.integration.fluid.FluidSharedStorage;
import org.dave.CompactMachines.integration.gas.GasSharedStorage;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.integration.redstoneflux.FluxStorageAccess;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;

/**
 * Storage-facing implementation for {@link TileEntityMachine}. Keeps the tile class focused on lifecycle, room and
 * integration orchestration while the repetitive inventory/fluid/gas/energy forwarding lives here.
 */
public final class MachineStorageFacade {

    private final TileEntityMachine machine;

    public MachineStorageFacade(TileEntityMachine machine) {
        this.machine = machine;
    }

    public ItemStack getStackInSlot(int slotIndex) {
        if (machine.coords < 0) {
            return null;
        }
        ItemSharedStorage storage = machine.getStorage(slotIndex);
        return storage == null ? null : storage.getStackInSlot(0);
    }

    public ItemStack decrStackSize(int slotIndex, int decreaseAmount) {
        if (machine.coords < 0) {
            return null;
        }
        ItemSharedStorage storage = machine.getStorage(slotIndex);
        return storage == null ? null : storage.decrStackSize(0, decreaseAmount);
    }

    public ItemStack getStackInSlotOnClosing(int slotIndex) {
        if (machine.coords < 0) {
            return null;
        }
        ItemSharedStorage storage = machine.getStorage(slotIndex);
        return storage == null ? null : storage.getStackInSlotOnClosing(0);
    }

    public void setInventorySlotContents(int slotIndex, ItemStack itemStack) {
        if (machine.coords < 0) {
            return;
        }

        ItemSharedStorage storage = machine.getStorage(slotIndex);
        if (storage == null) {
            return;
        }

        storage.setAutoHoppingToInside(true);
        storage.setDirty();
        storage.setInventorySlotContents(0, itemStack);
    }

    public int getInventoryStackLimit() {
        return machine.coords < 0 ? 0 : 64;
    }

    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return machine.coords >= 0;
    }

    public boolean canInsertItem(int slotIndex, ItemStack itemStack) {
        return machine.coords >= 0 && machine.getStorage(slotIndex) != null;
    }

    public boolean canExtractItem(int slotIndex, ItemStack itemStack) {
        return machine.coords >= 0 && machine.getStorage(slotIndex) != null;
    }

    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (machine.coords < 0 || resource == null) {
            return 0;
        }

        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        if (storage == null) {
            return 0;
        }

        if (doFill && resource.amount > 0) {
            storage.setAutoHoppingToInside(true);
            storage.setDirty();
        }
        return storage.fill(from, resource, doFill);
    }

    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? null : storage.drain(from, maxDrain, doDrain);
    }

    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? null : storage.drain(from, resource, doDrain);
    }

    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        if (machine.coords < 0) {
            return false;
        }
        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage != null && storage.canDrain(from, fluid);
    }

    public boolean canFill(ForgeDirection from, Fluid fluid) {
        if (machine.coords < 0) {
            return false;
        }
        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage != null && storage.canFill(from, fluid);
    }

    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? new FluidTankInfo[0] : storage.getTankInfo(from);
    }

    public FluidStack getFluid(int side) {
        FluidSharedStorage storage = machine.getStorageFluid(side);
        return storage == null ? null : storage.getFluid();
    }

    public FluidStack getFluid(ForgeDirection from) {
        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? null : storage.getFluid();
    }

    public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        if (machine.coords < 0 || !ConfigurationHandler.enableIntegrationMekanism
            || stack == null
            || stack.amount <= 0) {
            return 0;
        }

        GasSharedStorage storage = machine.getStorageGas(from.ordinal());
        if (storage == null) {
            return 0;
        }

        int received = storage.receiveGas(from, stack, doTransfer);
        if (doTransfer && received > 0) {
            storage.setAutoHoppingToInside(true);
            storage.setDirty();
        }
        return received;
    }

    public GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
        GasSharedStorage storage = machine.getStorageGas(from.ordinal());
        return storage == null ? null : storage.drawGas(from, amount, doTransfer);
    }

    public boolean canReceiveGas(ForgeDirection from, Gas type) {
        GasSharedStorage storage = machine.getStorageGas(from.ordinal());
        return storage != null && storage.canReceiveGas(from, type);
    }

    public boolean canDrawGas(ForgeDirection from, Gas type) {
        GasSharedStorage storage = machine.getStorageGas(from.ordinal());
        return storage != null && storage.canDrawGas(from, type);
    }

    public boolean canTubeConnect() {
        return machine.coords >= 0 && ConfigurationHandler.enableIntegrationMekanism;
    }

    public GasStack getGasContents(ForgeDirection from) {
        GasSharedStorage storage = machine.getStorageGas(from.ordinal());
        return storage == null ? null : storage.getGasContents();
    }

    public boolean canConnectEnergy() {
        return machine.coords >= 0;
    }

    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        if (machine.coords < 0) {
            return 0;
        }

        FluxStorageAccess storage = machine.getStorageFlux(from.ordinal());
        if (storage == null) {
            return 0;
        }

        if (!simulate && maxReceive > 0) {
            storage.setAutoHoppingToInside(true);
            storage.setDirty();
        }
        return storage.receiveEnergy(maxReceive, simulate);
    }

    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        FluxStorageAccess storage = machine.getStorageFlux(from.ordinal());
        return storage == null ? 0 : storage.extractEnergy(maxExtract, simulate);
    }

    public int getEnergyStored(ForgeDirection from) {
        FluxStorageAccess storage = machine.getStorageFlux(from.ordinal());
        return storage == null ? 0 : storage.getEnergyStored();
    }

    public int getMaxEnergyStored(ForgeDirection from) {
        FluxStorageAccess storage = machine.getStorageFlux(from.ordinal());
        return storage == null ? 0 : storage.getMaxEnergyStored();
    }

    public boolean isUseableByPlayer(EntityPlayer player) {
        return false;
    }
}
