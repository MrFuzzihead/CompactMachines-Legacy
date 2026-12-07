package org.dave.CompactMachines.integration.computercraft;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralProvider;

/**
 * Exposes the peripheral on the opposite side of a tunnel to ComputerCraft. A wired modem computer can therefore see
 * the peripheral connected on the matching overworld machine face, and vice versa.
 */
public final class TunnelPeripheralProvider implements IPeripheralProvider {

    @Override
    public IPeripheral getPeripheral(World world, int x, int y, int z, int side) {
        if (world == null || world.isRemote || side < 0 || side >= 6) {
            return null;
        }

        TileEntity tile = world.getTileEntity(x, y, z);
        TileEntity remote = null;
        ForgeDirection remoteSide = ForgeDirection.UNKNOWN;

        if (tile instanceof TileEntityTunnel) {
            TileEntityTunnel tunnel = (TileEntityTunnel) tile;
            remote = TunnelLinkResolver.getOutsideTile(tunnel);
            remoteSide = ForgeDirection.getOrientation(tunnel.side)
                .getOpposite();
        } else if (tile instanceof TileEntityMachine) {
            TileEntityMachine machine = (TileEntityMachine) tile;
            TileEntityTunnel tunnel = TunnelLinkResolver.findTunnel(machine, side);
            if (tunnel != null) {
                remote = TunnelLinkResolver.getInsideTile(machine, side);
                remoteSide = ForgeDirection.getOrientation(side);
            }
        }

        if (remote == null || remote instanceof TileEntityTunnel || remote instanceof TileEntityMachine) {
            return null;
        }

        IPeripheral peripheral = ComputerCraftAPI
            .getPeripheralAt(remote.getWorldObj(), remote.xCoord, remote.yCoord, remote.zCoord, remoteSide.ordinal());
        return peripheral == null ? null : new TunnelPeripheral(peripheral);
    }
}
