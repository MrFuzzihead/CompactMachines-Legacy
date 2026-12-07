package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.integration.redstoneflux.FluxStorageAccess;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

import cofh.api.energy.IEnergyHandler;

/**
 * Sided RF view for the compact machine block. Tunnel-backed faces delegate directly to the adjacent energy handler;
 * faces without a tunnel keep the legacy shared-storage fallback for the remaining integrations.
 */
final class MachineEnergyProxy {

    private final TileEntityMachine machine;

    MachineEnergyProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    boolean canConnectEnergy(ForgeDirection from) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        return handler != null ? handler.canConnectEnergy(from) : machine.coords >= 0;
    }

    int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.receiveEnergy(from, maxReceive, simulate);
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

    int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.extractEnergy(from, maxExtract, simulate);
        }

        FluxStorageAccess storage = machine.getStorageFlux(from.ordinal());
        return storage == null ? 0 : storage.extractEnergy(maxExtract, simulate);
    }

    int getEnergyStored(ForgeDirection from) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.getEnergyStored(from);
        }

        FluxStorageAccess storage = machine.getStorageFlux(from.ordinal());
        return storage == null ? 0 : storage.getEnergyStored();
    }

    int getMaxEnergyStored(ForgeDirection from) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.getMaxEnergyStored(from);
        }

        FluxStorageAccess storage = machine.getStorageFlux(from.ordinal());
        return storage == null ? 0 : storage.getMaxEnergyStored();
    }
}
