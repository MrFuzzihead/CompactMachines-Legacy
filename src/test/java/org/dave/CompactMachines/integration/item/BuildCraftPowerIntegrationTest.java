package org.dave.CompactMachines.integration.item;

import java.lang.reflect.Field;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import buildcraft.api.transport.IPipeTile;
import buildcraft.transport.Pipe;
import buildcraft.transport.PipeTransportPower;
import cofh.api.energy.IEnergyHandler;

public class BuildCraftPowerIntegrationTest {

    @Test
    public void aPowerPipeIsAUsableRfSink() throws Exception {
        TileEntity tile = Mockito.mock(
            TileEntity.class,
            Mockito.withSettings()
                .extraInterfaces(IPipeTile.class));
        IPipeTile pipeTile = (IPipeTile) tile;
        Pipe<?> pipe = Mockito.mock(Pipe.class);
        PipeTransportPower transport = Mockito.mock(PipeTransportPower.class);
        Field transportField = Pipe.class.getDeclaredField("transport");
        transportField.setAccessible(true);
        transportField.set(pipe, transport);

        Mockito.when(pipeTile.getPipeType())
            .thenReturn(IPipeTile.PipeType.POWER);
        Mockito.when(pipeTile.getPipe())
            .thenReturn(pipe);
        Mockito.when(transport.receiveEnergy(ForgeDirection.SOUTH, 100))
            .thenReturn(100.0D);

        IEnergyHandler handler = BuildCraftPowerIntegration.asEnergyHandler(tile, ForgeDirection.SOUTH);

        Assert.assertNotNull(handler);
        Assert.assertEquals(100, handler.receiveEnergy(ForgeDirection.SOUTH, 100, false));
        Mockito.verify(transport)
            .receiveEnergy(ForgeDirection.SOUTH, 100);
    }

    @Test
    public void aNonPowerPipeIsNotAnRfEndpoint() {
        TileEntity tile = Mockito.mock(
            TileEntity.class,
            Mockito.withSettings()
                .extraInterfaces(IPipeTile.class));
        IPipeTile pipe = (IPipeTile) tile;
        Mockito.when(pipe.getPipeType())
            .thenReturn(IPipeTile.PipeType.ITEM);

        Assert.assertNull(BuildCraftPowerIntegration.asEnergyHandler(tile, ForgeDirection.NORTH));
    }
}
