package org.dave.CompactMachines.tileentity;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;

/**
 * Sided EU view for the compact machine block. Tunnel-backed faces delegate directly to the adjacent IC2 energy
 * tile; no shared EU buffer is involved.
 */
final class MachineEUProxy {

    private final TileEntityMachine machine;

    MachineEUProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    boolean acceptsEnergyFrom(TileEntity emitter, ForgeDirection from) {
        IEnergySink sink = TunnelLinkResolver.getInsideEnergySink(machine, from.ordinal());
        return sink != null && sink.acceptsEnergyFrom(emitter, from);
    }

    double getDemandedEnergy() {
        double demanded = 0.0D;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEnergySink sink = TunnelLinkResolver.getInsideEnergySink(machine, direction.ordinal());
            if (sink != null) {
                demanded += sink.getDemandedEnergy();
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
            }
        }
        return highest;
    }

    double injectEnergy(ForgeDirection from, double amount, double voltage) {
        IEnergySink sink = TunnelLinkResolver.getInsideEnergySink(machine, from.ordinal());
        return sink == null ? amount : sink.injectEnergy(from, amount, voltage);
    }

    boolean emitsEnergyTo(TileEntity receiver, ForgeDirection from) {
        IEnergySource source = TunnelLinkResolver.getInsideEnergySource(machine, from.ordinal());
        return source != null && source.emitsEnergyTo(receiver, from);
    }

    double getOfferedEnergy() {
        double offered = 0.0D;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEnergySource source = TunnelLinkResolver.getInsideEnergySource(machine, direction.ordinal());
            if (source != null) {
                offered += source.getOfferedEnergy();
            }
        }
        return offered;
    }

    void drawEnergy(double amount) {
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEnergySource source = TunnelLinkResolver.getInsideEnergySource(machine, direction.ordinal());
            if (source != null && amount > 0.0D) {
                double before = source.getOfferedEnergy();
                source.drawEnergy(Math.min(amount, before));
                amount -= Math.min(amount, before);
            }
        }
    }

    int getSourceTier() {
        int highest = 0;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEnergySource source = TunnelLinkResolver.getInsideEnergySource(machine, direction.ordinal());
            if (source != null) {
                highest = Math.max(highest, source.getSourceTier());
            }
        }
        return highest;
    }
}
