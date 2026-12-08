package org.dave.CompactMachines.api;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.utility.PlayerUtils;

/**
 * Read-only API for other mods that need to inspect Compact Machines rooms.
 *
 * <p>
 * The room id is the same value stored in machine item NBT as {@code coords} and in the machine tile entity. All
 * coordinates are in the machine dimension unless a method says otherwise. Methods return neutral values when the
 * server-side room store is unavailable, so callers do not need to special-case the client side.
 * </p>
 */
public final class CompactMachinesAPI {

    private CompactMachinesAPI() {}

    private static MachineSaveData data() {
        return CompactMachines.instance == null ? null : CompactMachines.instance.machineHandler;
    }

    public static int getMachineDimensionId() {
        return ConfigurationHandler.dimensionId;
    }

    public static boolean isMachineWorld(World world) {
        return world != null && world.provider != null
            && world.provider.dimensionId == ConfigurationHandler.dimensionId;
    }

    public static int getRoomCount() {
        MachineSaveData data = data();
        return data == null ? 0 : data.getRoomCount();
    }

    public static Set<Integer> getRoomIds() {
        MachineSaveData data = data();
        return data == null ? Collections.<Integer>emptySet() : data.getRoomIds();
    }

    public static boolean roomExists(int roomId) {
        MachineSaveData data = data();
        return data != null && data.hasRoomSize(roomId);
    }

    /**
     * Returns the machine-size metadata (0..5), or -1 if the room does not exist.
     */
    public static int getRoomSize(int roomId) {
        MachineSaveData data = data();
        return data == null ? -1 : data.getRoomSize(roomId);
    }

    /**
     * Returns the interior edge length of the room, or -1 if the room does not exist.
     */
    public static int getRoomInteriorSize(int roomId) {
        int size = getRoomSize(roomId);
        return size < 0 ? -1 : Reference.getBoxSize(size);
    }

    /**
     * Returns the room origin in the machine dimension. The room extends from this position through
     * {@code +interiorSize} on each axis. Returns {@code null} for an unknown room.
     */
    public static ChunkCoordinates getRoomOrigin(int roomId) {
        MachineSaveData data = data();
        if (data == null || !data.hasRoomSize(roomId)) {
            return null;
        }
        return data.getRoomOrigin(roomId);
    }

    /**
     * Returns a copy of the saved spawn location (x, y, z, yaw, pitch), or {@code null} for an unknown room.
     */
    public static double[] getRoomSpawn(int roomId) {
        MachineSaveData data = data();
        if (data == null || !data.hasRoomSize(roomId)) {
            return null;
        }
        return data.getSpawnLocation(roomId)
            .clone();
    }

    /**
     * Resolves the room containing a position in the machine dimension, or -1.
     */
    public static int getRoomIdAt(int x, int y, int z) {
        MachineSaveData data = data();
        return data == null ? -1 : data.getRoomIdAt(x, y, z);
    }

    /**
     * Resolves the room containing a position in the given world, or -1 when the world is not the machine dimension.
     */
    public static int getRoomIdAt(World world, int x, int y, int z) {
        return isMachineWorld(world) ? getRoomIdAt(x, y, z) : -1;
    }

    /**
     * Returns the room the player is currently inside, or -1 if the player is not in a room.
     */
    public static int getRoomIdForPlayer(EntityPlayer player) {
        if (player == null || !isMachineWorld(player.worldObj)) {
            return -1;
        }
        int historyRoom = PlayerUtils.getPlayerCoords(player);
        if (historyRoom >= 0) {
            return historyRoom;
        }
        return getRoomIdAt((int) Math.floor(player.posX), (int) Math.floor(player.posY), (int) Math.floor(player.posZ));
    }

    public static String getRoomOwnerName(int roomId) {
        MachineSaveData data = data();
        return data == null ? null : data.getRoomOwnerName(roomId);
    }

    public static UUID getRoomOwner(int roomId) {
        MachineSaveData data = data();
        return data == null ? null : data.getRoomOwner(roomId);
    }

    public static boolean isRoomLocked(int roomId) {
        MachineSaveData data = data();
        return data != null && data.isLocked(roomId);
    }

    public static int getBedLocation(EntityPlayer player) {
        MachineSaveData data = data();
        return data == null ? -1 : data.getBedLocation(player);
    }

    public static boolean canAccessRoom(EntityPlayer player, int roomId) {
        MachineSaveData data = data();
        return data == null || data.canAccess(roomId, player);
    }

    public static Map<UUID, String> getRoomAllowlist(int roomId) {
        MachineSaveData data = data();
        return data == null ? Collections.<UUID, String>emptyMap() : data.getAllowlist(roomId);
    }
}
