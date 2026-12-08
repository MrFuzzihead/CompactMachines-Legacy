package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;

/** Sided gas view for the compact machine block. */
final class MachineGasProxy {

    private final TileEntityMachine machine;

    MachineGasProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        if (!ConfigurationHandler.enableIntegrationMekanism) {
            return 0;
        }
        IGasHandler handler = TunnelLinkResolver.getInsideGasHandler(machine, from.ordinal());
        return handler == null ? 0 : handler.receiveGas(from, stack, doTransfer);
    }

    GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
        if (!ConfigurationHandler.enableIntegrationMekanism) {
            return null;
        }
        IGasHandler handler = TunnelLinkResolver.getInsideGasHandler(machine, from.ordinal());
        return handler == null ? null : handler.drawGas(from, amount, doTransfer);
    }

    boolean canReceiveGas(ForgeDirection from, Gas type) {
        if (!ConfigurationHandler.enableIntegrationMekanism) {
            return false;
        }
        IGasHandler handler = TunnelLinkResolver.getInsideGasHandler(machine, from.ordinal());
        return handler != null && handler.canReceiveGas(from, type);
    }

    boolean canDrawGas(ForgeDirection from, Gas type) {
        if (!ConfigurationHandler.enableIntegrationMekanism) {
            return false;
        }
        IGasHandler handler = TunnelLinkResolver.getInsideGasHandler(machine, from.ordinal());
        return handler != null && handler.canDrawGas(from, type);
    }

    boolean canTubeConnect() {
        if (!ConfigurationHandler.enableIntegrationMekanism) {
            return false;
        }
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (TunnelLinkResolver.findTunnel(machine, direction.ordinal()) != null) {
                return true;
            }
        }
        return false;
    }
}
