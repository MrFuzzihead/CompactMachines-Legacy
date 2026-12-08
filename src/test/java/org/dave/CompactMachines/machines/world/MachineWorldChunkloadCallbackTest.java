package org.dave.CompactMachines.machines.world;

import java.util.Collections;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

public class MachineWorldChunkloadCallbackTest {

    private int originalMode;
    private int originalDistance;

    @Before
    public void rememberConfig() {
        originalMode = ConfigurationHandler.chunkLoadingMode;
        originalDistance = ConfigurationHandler.cubeDistance;
        ConfigurationHandler.cubeDistance = 64;
    }

    @After
    public void restoreConfig() {
        ConfigurationHandler.chunkLoadingMode = originalMode;
        ConfigurationHandler.cubeDistance = originalDistance;
    }

    private static Ticket ticketWithCoords(int... coords) {
        Ticket ticket = Mockito.mock(Ticket.class);
        NBTTagCompound data = new NBTTagCompound();
        data.setIntArray("coords", coords);
        Mockito.when(ticket.getModData())
            .thenReturn(data);
        Mockito.when(ticket.getMaxChunkListDepth())
            .thenReturn(4);
        return ticket;
    }

    @Test
    public void alwaysModeForcesRecordedRoomsAndKeepsTheTicket() {
        ConfigurationHandler.chunkLoadingMode = 1;
        Ticket ticket = ticketWithCoords(5);
        MachineWorldChunkloadCallback callback = new MachineWorldChunkloadCallback();

        try (MockedStatic<ForgeChunkManager> forge = Mockito.mockStatic(ForgeChunkManager.class)) {
            callback.ticketsLoaded(Collections.singletonList(ticket), Mockito.mock(World.class));

            forge.verify(
                () -> ForgeChunkManager
                    .forceChunk(ticket, new ChunkCoordIntPair((5 * ConfigurationHandler.cubeDistance) >> 4, 0)));
            forge.verify(() -> ForgeChunkManager.releaseTicket(ticket), Mockito.never());
        }
    }

    @Test
    public void neverAndSmartModesReleasePersistedTickets() {
        MachineWorldChunkloadCallback callback = new MachineWorldChunkloadCallback();

        ConfigurationHandler.chunkLoadingMode = 0;
        Ticket neverTicket = ticketWithCoords(5);
        try (MockedStatic<ForgeChunkManager> forge = Mockito.mockStatic(ForgeChunkManager.class)) {
            callback.ticketsLoaded(Collections.singletonList(neverTicket), Mockito.mock(World.class));
            forge.verify(() -> ForgeChunkManager.releaseTicket(neverTicket));
        }

        ConfigurationHandler.chunkLoadingMode = 2;
        Ticket smartTicket = ticketWithCoords(5);
        try (MockedStatic<ForgeChunkManager> forge = Mockito.mockStatic(ForgeChunkManager.class)) {
            callback.ticketsLoaded(Collections.singletonList(smartTicket), Mockito.mock(World.class));
            forge.verify(() -> ForgeChunkManager.releaseTicket(smartTicket));
        }
    }
}
