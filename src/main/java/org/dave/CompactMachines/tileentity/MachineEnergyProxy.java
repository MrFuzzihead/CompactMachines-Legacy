package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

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
        return handler != null && handler.canConnectEnergy(from);
    }

    int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        return handler == null ? 0 : handler.receiveEnergy(from, maxReceive, simulate);
    }

    int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        return handler == null ? 0 : handler.extractEnergy(from, maxExtract, simulate);
    }

    int getEnergyStored(ForgeDirection from) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        return handler == null ? 0 : handler.getEnergyStored(from);
    }

    int getMaxEnergyStored(ForgeDirection from) {
        IEnergyHandler handler = TunnelLinkResolver.getInsideEnergyHandler(machine, from.ordinal());
        return handler == null ? 0 : handler.getMaxEnergyStored(from);
    }
}
