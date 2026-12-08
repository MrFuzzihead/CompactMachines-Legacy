package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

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

        return 0;
    }

    FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.drain(from, maxDrain, doDrain);
        }

        return null;
    }

    FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.drain(from, resource, doDrain);
        }

        return null;
    }

    boolean canDrain(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.canDrain(from, fluid);
        }

        return false;
    }

    boolean canFill(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            return handler.canFill(from, fluid);
        }

        return false;
    }

    FluidTankInfo[] getTankInfo(ForgeDirection from) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            FluidTankInfo[] info = handler.getTankInfo(from);
            return info == null ? new FluidTankInfo[0] : info;
        }

        return new FluidTankInfo[0];
    }

    FluidStack getFluid(ForgeDirection from) {
        IFluidHandler handler = TunnelLinkResolver.getInsideFluidHandler(machine, from.ordinal());
        if (handler != null) {
            FluidTankInfo[] info = handler.getTankInfo(from);
            return info == null || info.length == 0 ? null : info[0].fluid;
        }

        return null;
    }
}
