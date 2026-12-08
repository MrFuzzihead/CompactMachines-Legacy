package org.dave.CompactMachines.machines.world;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.LoadingCallback;
import net.minecraftforge.common.ForgeChunkManager.Ticket;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.utility.LogHelper;

public class MachineWorldChunkloadCallback implements LoadingCallback {

    @Override
    public void ticketsLoaded(List<Ticket> tickets, World world) {
        int mode = ConfigurationHandler.chunkLoadingMode;

        // "Never" mode must release stale tickets from a previous session rather than leaving them active.
        if (mode == 0) {
            LogHelper.info("Chunkloading is disabled. Releasing previous tickets...");
            releaseAll(tickets);
            return;
        }

        // In smart mode the room is only forced while its machine tile is loaded, so drop the persisted tickets.
        if (mode == 2) {
            LogHelper.info("Chunkloading is in smart mode. Releasing previously requested tickets...");
            releaseAll(tickets);
            return;
        }

        LogHelper.info("Chunkloading is in always mode. Loading all previously loaded chunks.");
        MachineSaveData machineData = null;
        try {
            if (world != null && world.mapStorage != null) {
                machineData = (MachineSaveData) world.mapStorage.loadData(MachineSaveData.class, "MachineHandler");
            }
        } catch (Throwable ignored) {
            // The ticket still has the legacy formula fallback if the room data is not available yet.
        }
        for (Ticket ticket : tickets) {
            NBTTagCompound data = ticket.getModData();
            if (!data.hasKey("coords")) {
                // All callback tickets belong to this mod; a ticket without room coords has no useful payload.
                ForgeChunkManager.releaseTicket(ticket);
                continue;
            }

            int[] nbtCoords = data.getIntArray("coords");
            int maxChunks = ticket.getMaxChunkListDepth();
            int forcedChunks = 0;

            for (int coord : nbtCoords) {
                if (coord == -1) {
                    continue;
                }

                if (forcedChunks >= maxChunks) {
                    LogHelper.warn(
                        "Ticket contains more room coordinates than its chunk-list limit (" + maxChunks
                            + "); some rooms will not be force-loaded. Consider increasing the Forge ticket limit.");
                    break;
                }

                int originX = machineData == null ? coord * ConfigurationHandler.cubeDistance
                    : machineData.getRoomOrigin(coord).posX;
                int originZ = machineData == null ? 0 : machineData.getRoomOrigin(coord).posZ;
                ForgeChunkManager.forceChunk(ticket, new ChunkCoordIntPair(originX >> 4, originZ >> 4));
                forcedChunks++;
            }

            // A ticket with no valid coordinates is empty and should not linger in the save data.
            if (forcedChunks == 0) {
                ForgeChunkManager.releaseTicket(ticket);
            }
        }
    }

    private static void releaseAll(List<Ticket> tickets) {
        for (Ticket ticket : tickets) {
            ForgeChunkManager.releaseTicket(ticket);
        }
    }
}
