package org.dave.CompactMachines.machines.tools;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.tileentity.TileEntityTunnel;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

public class TunnelLinkResolverTest {

    @Test
    public void insideTileUsesTheTunnelOppositeSide() {
        World world = Mockito.mock(World.class);
        TileEntityTunnel tunnel = Mockito.mock(TileEntityTunnel.class);
        tunnel.xCoord = 10;
        tunnel.yCoord = 20;
        tunnel.zCoord = 30;
        tunnel.side = ForgeDirection.NORTH.ordinal();
        Mockito.when(tunnel.getWorldObj())
            .thenReturn(world);
        TileEntity neighbor = Mockito.mock(TileEntity.class);
        Mockito.when(world.blockExists(10, 20, 31))
            .thenReturn(true);
        Mockito.when(world.getTileEntity(10, 20, 31))
            .thenReturn(neighbor);

        Assert.assertSame(neighbor, TunnelLinkResolver.getInsideTile(tunnel));
    }

    @Test
    public void insideTileSkipsUnloadedNeighborsAndInvalidSides() {
        World world = Mockito.mock(World.class);
        TileEntityTunnel tunnel = Mockito.mock(TileEntityTunnel.class);
        tunnel.xCoord = 10;
        tunnel.yCoord = 20;
        tunnel.zCoord = 30;
        tunnel.side = ForgeDirection.NORTH.ordinal();
        Mockito.when(tunnel.getWorldObj())
            .thenReturn(world);
        Mockito.when(world.blockExists(10, 20, 31))
            .thenReturn(false);

        Assert.assertNull(TunnelLinkResolver.getInsideTile(tunnel));
        Mockito.verify(world, Mockito.never())
            .getTileEntity(10, 20, 31);

        tunnel.side = -1;
        Assert.assertNull(TunnelLinkResolver.getInsideTile(tunnel));
    }

    @Test
    public void outsideTileRejectsInvalidTunnelWithoutLookup() {
        TileEntityTunnel tunnel = Mockito.mock(TileEntityTunnel.class);
        tunnel.side = -1;

        Assert.assertNull(TunnelLinkResolver.getOutsideTile(tunnel));
        Assert.assertNull(TunnelLinkResolver.getOutsideTile(null));
    }
}
