package org.dave.CompactMachines.tileentity;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

import pneumaticCraft.api.tileentity.IAirHandler;
import pneumaticCraft.api.tileentity.IManoMeasurable;

/** Sided PneumaticCraft air view for the compact machine block. */
final class MachinePneumaticProxy {

    private final TileEntityMachine machine;

    MachinePneumaticProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    IAirHandler getAirHandler(ForgeDirection side) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft) {
            return null;
        }
        if (side != null && side != ForgeDirection.UNKNOWN) {
            return TunnelLinkResolver.getInsideAirHandler(machine, side.ordinal());
        }
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IAirHandler handler = TunnelLinkResolver.getInsideAirHandler(machine, direction.ordinal());
            if (handler != null) {
                return handler;
            }
        }
        return null;
    }

    void printManometerMessage(EntityPlayer player, List<String> lines) {
        IAirHandler handler = getAirHandler(ForgeDirection.UNKNOWN);
        if (handler instanceof IManoMeasurable) {
            ((IManoMeasurable) handler).printManometerMessage(player, lines);
        }
    }
}
