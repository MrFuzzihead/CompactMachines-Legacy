package org.dave.CompactMachines.tileentity;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.integration.ic2.EUStorageAccess;
import org.dave.CompactMachines.integration.ic2.IC2EnergyHelper;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;

/**
 * Sided EU view for the compact machine block. Direct sink/source endpoints are delegated exactly. A cable-to-cable
 * link uses the existing shared EU handoff because IC2 cables expose no injectable/extractable endpoint API.
 */
final class MachineEUProxy {

    private final TileEntityMachine machine;

    MachineEUProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    boolean acceptsEnergyFrom(TileEntity emitter, ForgeDirection from) {
        int side = resolveSide(from);
        IEnergySink sink = TunnelLinkResolver.getInsideEnergySink(machine, side);
        if (sink != null) {
            return sink.acceptsEnergyFrom(emitter, ForgeDirection.getOrientation(side));
        }
        return TunnelLinkResolver.findTunnel(machine, side) != null;
    }

    double getDemandedEnergy() {
        double demanded = 0.0D;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEnergySink sink = TunnelLinkResolver.getInsideEnergySink(machine, direction.ordinal());
            if (sink != null) {
                demanded += sink.getDemandedEnergy();
            } else if (TunnelLinkResolver.findTunnel(machine, direction.ordinal()) != null) {
                EUStorageAccess storage = machine.getStorageEU(direction.ordinal());
                if (storage != null) {
                    demanded += Math.max(0.0D, storage.getEUCapacity() - storage.getEUStored());
                }
            }
        }
        return demanded;
    }

    int getSinkTier() {
        int highest = 0;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEnergySink sink = TunnelLinkResolver.getInsideEnergySink(machine, direction.ordinal());
            if (sink != null) {
                highest = Math.max(highest, sink.getSinkTier());
            } else if (TunnelLinkResolver.findTunnel(machine, direction.ordinal()) != null) {
                highest = Math.max(highest, IC2EnergyHelper.MAX_CABLE_TIER);
            }
        }
        return highest;
    }

    double injectEnergy(ForgeDirection from, double amount, double voltage) {
        int side = resolveSide(from);
        IEnergySink sink = TunnelLinkResolver.getInsideEnergySink(machine, side);
        if (sink != null) {
            return sink.injectEnergy(ForgeDirection.getOrientation(side), amount, voltage);
        }
        if (TunnelLinkResolver.findTunnel(machine, side) == null) {
            return amount;
        }
        EUStorageAccess storage = machine.getStorageEU(side);
        return storage == null ? amount : amount - storage.receiveEU(amount, false);
    }

    boolean emitsEnergyTo(TileEntity receiver, ForgeDirection from) {
        int side = resolveSide(from);
        IEnergySource source = TunnelLinkResolver.getInsideEnergySource(machine, side);
        if (source != null) {
            return source.emitsEnergyTo(receiver, ForgeDirection.getOrientation(side));
        }
        return TunnelLinkResolver.findTunnel(machine, side) != null;
    }

    double getOfferedEnergy() {
        double offered = 0.0D;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEnergySource source = TunnelLinkResolver.getInsideEnergySource(machine, direction.ordinal());
            if (source != null) {
                offered += source.getOfferedEnergy();
            } else if (TunnelLinkResolver.findTunnel(machine, direction.ordinal()) != null) {
                EUStorageAccess storage = machine.getStorageEU(direction.ordinal());
                if (storage != null) {
                    offered += storage.getEUStored();
                }
            }
        }
        return offered;
    }

    void drawEnergy(double amount) {
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (amount <= 0.0D) {
                return;
            }
            IEnergySource source = TunnelLinkResolver.getInsideEnergySource(machine, direction.ordinal());
            if (source != null) {
                double before = source.getOfferedEnergy();
                source.drawEnergy(Math.min(amount, before));
                amount -= Math.min(amount, before);
            } else if (TunnelLinkResolver.findTunnel(machine, direction.ordinal()) != null) {
                EUStorageAccess storage = machine.getStorageEU(direction.ordinal());
                if (storage != null) {
                    amount -= storage.extractEU(Math.min(amount, storage.getEUStored()), false);
                }
            }
        }
    }

    private int resolveSide(ForgeDirection from) {
        if (TunnelLinkResolver.findTunnel(machine, from.ordinal()) != null) {
            return from.ordinal();
        }
        ForgeDirection opposite = from.getOpposite();
        return TunnelLinkResolver.findTunnel(machine, opposite.ordinal()) != null ? opposite.ordinal() : from.ordinal();
    }

    int getSourceTier() {
        int highest = 0;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEnergySource source = TunnelLinkResolver.getInsideEnergySource(machine, direction.ordinal());
            if (source != null) {
                highest = Math.max(highest, source.getSourceTier());
            } else if (TunnelLinkResolver.findTunnel(machine, direction.ordinal()) != null) {
                highest = Math.max(highest, IC2EnergyHelper.MAX_CABLE_TIER);
            }
        }
        return highest;
    }
}
