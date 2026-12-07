package org.dave.CompactMachines.tileentity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.integration.gas.GasSharedStorage;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;

/**
 * Optional gas storage forwarding for {@link TileEntityMachine}.
 */
public final class MachineStorageFacade {

    private final TileEntityMachine machine;

    public MachineStorageFacade(TileEntityMachine machine) {
        this.machine = machine;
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

    public boolean isUseableByPlayer(EntityPlayer player) {
        return false;
    }
}
