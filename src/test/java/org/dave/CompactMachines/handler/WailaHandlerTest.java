package org.dave.CompactMachines.handler;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.block.BlockTunnel;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import mcp.mobius.waila.api.ITaggedList;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

public class WailaHandlerTest {

    @Test
    public void commonTunnelRegistrationAvoidsDuplicateBodies() {
        IWailaRegistrar registrar = Mockito.mock(IWailaRegistrar.class);

        WailaHandler.callbackRegister(registrar);

        Mockito.verify(registrar)
            .registerHeadProvider(Mockito.any(IWailaDataProvider.class), Mockito.eq((Class) BlockTunnel.class));
        Mockito.verify(registrar)
            .registerBodyProvider(Mockito.any(IWailaDataProvider.class), Mockito.eq((Class) BlockTunnel.class));
    }

    @Test
    public void machineNbtIncludesRoomAndAccessData() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        machine.coords = 4;
        machine.meta = 2;
        machine.isUpgraded = true;

        NBTTagCompound tag = new WailaHandler().getNBTData(null, machine, new NBTTagCompound(), null, 0, 0, 0);

        Assert.assertEquals(4, tag.getInteger("room"));
        Assert.assertEquals(2, tag.getInteger("size"));
        Assert.assertTrue(tag.getBoolean("upgraded"));
    }

    @Test
    public void universalTunnelNbtIncludesRoomAndSide() {
        TileEntityTunnel tunnel = Mockito.mock(TileEntityTunnel.class);
        tunnel.coords = 9;
        tunnel.side = ForgeDirection.EAST.ordinal();

        NBTTagCompound tag = new WailaHandler().getNBTData(null, tunnel, null, null, 0, 0, 0);

        Assert.assertEquals(9, tag.getInteger("room"));
        Assert.assertEquals(ForgeDirection.EAST.ordinal(), tag.getInteger("side"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void wailaTailRemovesLegacyRFBarForMachinesAndTunnels() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        IWailaDataAccessor accessor = Mockito.mock(IWailaDataAccessor.class);
        Mockito.when(accessor.getTileEntity())
            .thenReturn(machine);
        ITaggedList<String, String> tooltip = Mockito.mock(ITaggedList.class);

        new WailaHandler().getWailaTail(null, tooltip, accessor, Mockito.mock(IWailaConfigHandler.class));

        Mockito.verify(tooltip)
            .removeEntries("RFEnergyStorage");
    }

    @Test
    public void tunnelWailaProvidesAHeader() {
        TileEntityTunnel tunnel = Mockito.mock(TileEntityTunnel.class);
        IWailaDataAccessor accessor = Mockito.mock(IWailaDataAccessor.class);
        Mockito.when(accessor.getTileEntity())
            .thenReturn(tunnel);

        List<String> lines = new ArrayList<String>();
        lines = new WailaHandler().getWailaHead(null, lines, accessor, Mockito.mock(IWailaConfigHandler.class));
        Assert.assertEquals(1, lines.size());
        Assert.assertFalse(
            lines.get(0)
                .contains("Unnamed"));
    }

    @Test
    public void wailaBodyHasOneRoomSectionPerTunnel() {
        TileEntityTunnel tunnel = Mockito.mock(TileEntityTunnel.class);
        tunnel.coords = 2;
        tunnel.side = ForgeDirection.EAST.ordinal();

        IWailaDataAccessor accessor = Mockito.mock(IWailaDataAccessor.class);
        Mockito.when(accessor.getTileEntity())
            .thenReturn(tunnel);
        Mockito.when(accessor.getNBTData())
            .thenReturn(new NBTTagCompound());
        Mockito.when(accessor.getSide())
            .thenReturn(ForgeDirection.EAST);

        List<String> lines = new ArrayList<String>();
        new WailaHandler().getWailaBody(null, lines, accessor, Mockito.mock(IWailaConfigHandler.class));

        long roomLines = lines.stream()
            .filter(line -> line.contains("waila.cm.room"))
            .count();
        Assert.assertEquals(1, roomLines);
    }
}
