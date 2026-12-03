package org.dave.CompactMachines.machines.tools;

import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import net.minecraftforge.common.ForgeChunkManager.Type;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.utility.LogHelper;

import com.google.common.collect.ImmutableSetMultimap;

public class ChunkLoadingTools {

    private static final String TICKET_COORDS = "coords";
    private static final String TICKET_USED_CHUNKS = "usedChunks";

    public static void disableMachine(TileEntityMachine machine) {
        disableMachine(machine.coords);
    }

    public static void disableMachine(int coords) {
        if (coords < 0 || CompactMachines.instance.machineHandler == null) {
            return;
        }

        World worldObj = CompactMachines.instance.machineHandler.getWorld();
        if (worldObj == null) {
            return;
        }

        for (Ticket ticket : uniqueTickets(worldObj)) {
            int[] ticketCoords = getTicketCoords(ticket);
            int slot = findSlot(ticketCoords, coords);
            if (slot < 0) {
                continue;
            }

            ForgeChunkManager.unforceChunk(ticket, roomChunk(coords));
            ticketCoords[slot] = -1;

            if (countUsedSlots(ticketCoords) == 0) {
                ForgeChunkManager.releaseTicket(ticket);
            } else {
                saveTicketCoords(ticket, ticketCoords);
            }

            CompactMachines.instance.machineHandler.markDirty();
            return;
        }

        CompactMachines.instance.machineHandler.markDirty();
    }

    public static boolean isCoordChunkLoaded(TileEntityMachine machine) {
        return isCoordChunkLoaded(machine.coords);
    }

    public static boolean isCoordChunkLoaded(int coords) {
        if (coords < 0 || CompactMachines.instance.machineHandler == null) {
            return false;
        }

        World worldObj = CompactMachines.instance.machineHandler.getWorld();
        if (worldObj == null) {
            return false;
        }

        for (Ticket ticket : uniqueTickets(worldObj)) {
            if (findSlot(getTicketCoords(ticket), coords) >= 0) {
                return true;
            }
        }

        return false;
    }

    public static void forceChunkLoad(int coord) {
        if (coord < 0 || CompactMachines.instance.machineHandler == null) {
            return;
        }

        World worldObj = CompactMachines.instance.machineHandler.getWorld();
        if (worldObj == null || ConfigurationHandler.chunkLoadingMode == 0) {
            return;
        }

        Ticket chunkTicket = findTicketWithFreeSlot(worldObj);
        if (chunkTicket == null) {
            chunkTicket = ForgeChunkManager.requestTicket(CompactMachines.instance, worldObj, Type.NORMAL);
        }

        if (chunkTicket == null) {
            return;
        }

        int[] ticketCoords = getTicketCoords(chunkTicket);
        if (findSlot(ticketCoords, coord) >= 0) {
            // Already recorded by this ticket; make sure the force is still applied after a reload.
            ForgeChunkManager.forceChunk(chunkTicket, roomChunk(coord));
            return;
        }

        int slot = firstFreeSlot(ticketCoords);
        if (slot < 0) {
            // A ticket found by findTicketWithFreeSlot should never be full, but guard against a stale array.
            chunkTicket = ForgeChunkManager.requestTicket(CompactMachines.instance, worldObj, Type.NORMAL);
            if (chunkTicket == null) {
                return;
            }
            ticketCoords = getTicketCoords(chunkTicket);
            slot = firstFreeSlot(ticketCoords);
        }

        if (slot < 0) {
            LogHelper.warn("No free chunk-ticket slot found for room " + coord + "; room will not be force-loaded.");
            return;
        }

        ticketCoords[slot] = coord;
        saveTicketCoords(chunkTicket, ticketCoords);
        ForgeChunkManager.forceChunk(chunkTicket, roomChunk(coord));
    }

    private static Ticket findTicketWithFreeSlot(World worldObj) {
        for (Ticket ticket : uniqueTickets(worldObj)) {
            if (firstFreeSlot(getTicketCoords(ticket)) >= 0) {
                return ticket;
            }
        }
        return null;
    }

    private static Set<Ticket> uniqueTickets(World worldObj) {
        ImmutableSetMultimap<ChunkCoordIntPair, Ticket> persistentChunks = ForgeChunkManager
            .getPersistentChunksFor(worldObj);
        Set<Ticket> tickets = Collections.newSetFromMap(new IdentityHashMap<Ticket, Boolean>());
        tickets.addAll(persistentChunks.values());
        return tickets;
    }

    private static int[] getTicketCoords(Ticket ticket) {
        NBTTagCompound data = ticket.getModData();
        int maxDepth = ticket.getMaxChunkListDepth();
        int[] coords = new int[maxDepth];
        Arrays.fill(coords, -1);

        if (!data.hasKey(TICKET_COORDS)) {
            return coords;
        }

        int[] stored = data.getIntArray(TICKET_COORDS);
        if (stored.length > maxDepth) {
            LogHelper.warn(
                "A chunk ticket has " + stored.length
                    + " recorded rooms but its current list limit is "
                    + maxDepth
                    + "; excess rooms will not be restored.");
        }

        System.arraycopy(stored, 0, coords, 0, Math.min(stored.length, maxDepth));
        return coords;
    }

    private static void saveTicketCoords(Ticket ticket, int[] coords) {
        NBTTagCompound data = ticket.getModData();
        data.setIntArray(TICKET_COORDS, coords);
        data.setInteger(TICKET_USED_CHUNKS, countUsedSlots(coords));
    }

    private static int firstFreeSlot(int[] coords) {
        for (int i = 0; i < coords.length; i++) {
            if (coords[i] == -1) {
                return i;
            }
        }
        return -1;
    }

    private static int findSlot(int[] coords, int coord) {
        for (int i = 0; i < coords.length; i++) {
            if (coords[i] == coord) {
                return i;
            }
        }
        return -1;
    }

    private static int countUsedSlots(int[] coords) {
        int used = 0;
        for (int coord : coords) {
            if (coord != -1) {
                used++;
            }
        }
        return used;
    }

    private static ChunkCoordIntPair roomChunk(int coord) {
        return new ChunkCoordIntPair((coord * ConfigurationHandler.cubeDistance) >> 4, 0);
    }
}
