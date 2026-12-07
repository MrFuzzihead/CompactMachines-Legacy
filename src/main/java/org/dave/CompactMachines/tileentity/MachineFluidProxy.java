package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.dave.CompactMachines.integration.fluid.FluidSharedStorage;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

/**
 * Sided fluid view for the compact machine block. Faces with a wall tunnel delegate directly to the inventory
 * adjacent to that tunnel; faces without one retain the legacy shared-storage fallback for the remaining integrations.
 */
final class MachineFluidProxy {

    private final TileEntityMachine machine;

    MachineFluidProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.fill(from, resource, doFill);
        }

        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? 0 : storage.fill(from, resource, doFill);
    }

    FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.drain(from, maxDrain, doDrain);
        }

        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? null : storage.drain(from, maxDrain, doDrain);
    }

    FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.drain(from, resource, doDrain);
        }

        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? null : storage.drain(from, resource, doDrain);
    }

    boolean canDrain(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.canDrain(from, fluid);
        }

        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage != null && storage.canDrain(from, fluid);
    }

    boolean canFill(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.canFill(from, fluid);
        }

        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage != null && storage.canFill(from, fluid);
    }

    FluidTankInfo[] getTankInfo(ForgeDirection from) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.getTankInfo(from);
        }

        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? new FluidTankInfo[0] : storage.getTankInfo(from);
    }

    FluidStack getFluid(ForgeDirection from) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            FluidTankInfo[] info = handler.getTankInfo(from);
            return info == null || info.length == 0 ? null : info[0].fluid;
        }

        FluidSharedStorage storage = machine.getStorageFluid(from.ordinal());
        return storage == null ? null : storage.getFluid();
    }
}
