package org.dave.CompactMachines.machines.tools;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import net.minecraftforge.common.ForgeChunkManager.Type;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import com.google.common.collect.ImmutableSetMultimap;

public class ChunkLoadingToolsTest {

    private int originalMode;
    private int originalDistance;
    private CompactMachines originalInstance;

    @Before
    public void remember() {
        originalMode = ConfigurationHandler.chunkLoadingMode;
        originalDistance = ConfigurationHandler.cubeDistance;
        originalInstance = CompactMachines.instance;
        ConfigurationHandler.chunkLoadingMode = 1;
        ConfigurationHandler.cubeDistance = 64;
    }

    @After
    public void restore() {
        ConfigurationHandler.chunkLoadingMode = originalMode;
        ConfigurationHandler.cubeDistance = originalDistance;
        CompactMachines.instance = originalInstance;
    }

    private static Ticket ticket(int maxDepth, int... coords) {
        Ticket ticket = Mockito.mock(Ticket.class);
        NBTTagCompound data = new NBTTagCompound();
        data.setIntArray("coords", coords);
        Mockito.when(ticket.getModData())
            .thenReturn(data);
        Mockito.when(ticket.getMaxChunkListDepth())
            .thenReturn(maxDepth);
        return ticket;
    }

    private static MachineSaveData machineData(World world) {
        MachineSaveData data = Mockito.mock(MachineSaveData.class);
        Mockito.when(data.getWorld())
            .thenReturn(world);
        CompactMachines instance = Mockito.mock(CompactMachines.class);
        instance.machineHandler = data;
        CompactMachines.instance = instance;
        return data;
    }

    private static ImmutableSetMultimap<ChunkCoordIntPair, Ticket> persistent(Ticket ticket, int coord) {
        return ImmutableSetMultimap.of(new ChunkCoordIntPair((coord * 64) >> 4, 0), ticket);
    }

    @Test
    public void forcedLoadingRequestsATicketAndRecordsTheRoom() {
        World world = Mockito.mock(World.class);
        machineData(world);
        Ticket ticket = ticket(4);

        try (MockedStatic<ForgeChunkManager> forge = Mockito.mockStatic(ForgeChunkManager.class)) {
            forge.when(() -> ForgeChunkManager.getPersistentChunksFor(world))
                .thenReturn(ImmutableSetMultimap.<ChunkCoordIntPair, Ticket>of());
            forge.when(() -> ForgeChunkManager.requestTicket(Mockito.any(), Mockito.any(), Mockito.eq(Type.NORMAL)))
                .thenReturn(ticket);

            ChunkLoadingTools.forceChunkLoad(5);

            forge.verify(() -> ForgeChunkManager.forceChunk(Mockito.eq(ticket), Mockito.any(ChunkCoordIntPair.class)));
            int[] coords = ticket.getModData()
                .getIntArray("coords");
            Assert.assertEquals(5, coords[0]);
            Assert.assertEquals(
                1,
                ticket.getModData()
                    .getInteger("usedChunks"));
        }
    }

    @Test
    public void anExistingTicketWithAFreeSlotIsReused() {
        World world = Mockito.mock(World.class);
        machineData(world);
        Ticket ticket = ticket(4);

        try (MockedStatic<ForgeChunkManager> forge = Mockito.mockStatic(ForgeChunkManager.class)) {
            forge.when(() -> ForgeChunkManager.getPersistentChunksFor(world))
                .thenReturn(ImmutableSetMultimap.of(new ChunkCoordIntPair(0, 0), ticket));

            ChunkLoadingTools.forceChunkLoad(5);

            forge.verify(
                () -> ForgeChunkManager.requestTicket(Mockito.any(), Mockito.any(), Mockito.any()),
                Mockito.never());
            Assert.assertEquals(
                5,
                ticket.getModData()
                    .getIntArray("coords")[0]);
        }
    }

    @Test
    public void disablingARoomUnforcesAndReleasesAnEmptyTicket() {
        World world = Mockito.mock(World.class);
        machineData(world);
        Ticket ticket = ticket(4, 5);

        try (MockedStatic<ForgeChunkManager> forge = Mockito.mockStatic(ForgeChunkManager.class)) {
            forge.when(() -> ForgeChunkManager.getPersistentChunksFor(world))
                .thenReturn(persistent(ticket, 5));

            ChunkLoadingTools.disableMachine(5);

            forge
                .verify(() -> ForgeChunkManager.unforceChunk(Mockito.eq(ticket), Mockito.any(ChunkCoordIntPair.class)));
            forge.verify(() -> ForgeChunkManager.releaseTicket(ticket));
        }
    }

    @Test
    public void loadedRoomIsReportedFromTheTicketCoords() {
        World world = Mockito.mock(World.class);
        machineData(world);
        Ticket ticket = ticket(4, 5);

        try (MockedStatic<ForgeChunkManager> forge = Mockito.mockStatic(ForgeChunkManager.class)) {
            forge.when(() -> ForgeChunkManager.getPersistentChunksFor(world))
                .thenReturn(persistent(ticket, 5));

            Assert.assertTrue(ChunkLoadingTools.isCoordChunkLoaded(5));
            Assert.assertFalse(ChunkLoadingTools.isCoordChunkLoaded(6));
        }
    }
}
