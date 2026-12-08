package org.dave.CompactMachines.tileentity;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

import mrtjp.projectred.api.IBundledEmitter;

/** Sided ProjectRed bundled-redstone view for the compact machine block. */
final class MachineBundledProxy {

    private final TileEntityMachine machine;

    MachineBundledProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    byte[] getBundledSignal(int side) {
        if (!ConfigurationHandler.enableIntegrationProjectRed) {
            return null;
        }
        IBundledEmitter emitter = TunnelLinkResolver.getInsideBundledEmitter(machine, side);
        return emitter == null ? null : emitter.getBundledSignal(side);
    }

    boolean canConnectBundled(int side) {
        return ConfigurationHandler.enableIntegrationProjectRed && TunnelLinkResolver.findTunnel(machine, side) != null;
    }
}
