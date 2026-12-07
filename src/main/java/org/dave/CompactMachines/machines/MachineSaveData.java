package org.dave.CompactMachines.machines;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.tools.ChunkLoadingTools;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.network.MessageMachinePositions;
import org.dave.CompactMachines.network.PacketHandler;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.utility.LogHelper;
import org.dave.CompactMachines.utility.PlayerUtils;

public class MachineSaveData extends WorldSavedData {

    public static final int DATA_VERSION = 2;

    int nextCoord;
    int dataVersion = DATA_VERSION;
    private World worldObj;

    HashMap<Integer, double[]> spawnPoints = new HashMap<Integer, double[]>();
    HashMap<Integer, Integer> roomSizes = new HashMap<Integer, Integer>();
    HashMap<Integer, UUID> roomOwners = new HashMap<Integer, UUID>();
    HashMap<Integer, String> roomOwnerNames = new HashMap<Integer, String>();
    HashMap<Integer, Boolean> roomLocks = new HashMap<Integer, Boolean>();
    HashMap<Integer, HashMap<UUID, String>> roomAllowlists = new HashMap<Integer, HashMap<UUID, String>>();
    HashMap<UUID, Integer> bedLocations = new HashMap<UUID, Integer>();
    HashMap<Integer, ChunkCoordinates> roomPositions = new HashMap<Integer, ChunkCoordinates>();
    HashMap<Integer, HashMap<Integer, ChunkCoordinates>> redstoneTunnels = new HashMap<Integer, HashMap<Integer, ChunkCoordinates>>();
    HashMap<Integer, HashMap<Integer, ChunkCoordinates>> tunnels = new HashMap<Integer, HashMap<Integer, ChunkCoordinates>>();
    HashMap<Integer, HashMap<Integer, double[]>> euCableHandoffs = new HashMap<Integer, HashMap<Integer, double[]>>();

    private static HashMap<Integer, ChunkCoordinates> clientRoomPositions = new HashMap<Integer, ChunkCoordinates>();
    private static HashMap<Integer, Integer> clientRoomSizes = new HashMap<Integer, Integer>();

    public MachineSaveData(String s) {
        super(s);

        nextCoord = 0;
    }

    public MachineSaveData(World worldObj) {
        this("MachineHandler");
        this.worldObj = worldObj;
    }

    public void setCoordSpawnpoint(EntityPlayerMP player) {
        int lastCoord = PlayerUtils.getPlayerCoords(player);
        if (lastCoord > -1 && roomSizes.containsKey(lastCoord)) {
            int roomSize = Reference.getBoxSize(roomSizes.get(lastCoord));
            AxisAlignedBB bb = CubeTools.getBoundingBoxForCube(lastCoord, roomSize);

            if (bb.isVecInside(Vec3.createVectorHelper(player.posX, player.posY, player.posZ))) {
                spawnPoints.put(
                    lastCoord,
                    new double[] { player.posX, player.posY, player.posZ, player.rotationYaw, player.rotationPitch });
            }
        }

        this.markDirty();
    }

    public double[] getSpawnLocation(int coord) {
        ChunkCoordinates origin = getRoomOrigin(coord);
        double[] destination = new double[] { origin.posX + 1.5, 42, origin.posZ + 1.5 };
        if (spawnPoints.containsKey(coord)) {
            destination = spawnPoints.get(coord);
        } else if (roomSizes.containsKey(coord)) {
            int size = Reference.getBoxSize(roomSizes.get(coord));

            destination = new double[] { origin.posX + 0.5 + size / 2, 42, origin.posZ + 0.5 + size / 2 };
        }

        return destination;
    }

    public int createOrGetChunk(TileEntityMachine machine) {
        return createOrGetChunk(machine, null);
    }

    public int createOrGetChunk(TileEntityMachine machine, EntityPlayer player) {
        if (machine.coords >= 0) {
            if (!roomSizes.containsKey(machine.coords)) {
                // A restored/commanded machine can point at a room whose metadata was lost. Rebuild the room around
                // the existing id rather than leaving the player in a void or reusing the id for another machine.
                try {
                    if (!roomPositions.containsKey(machine.coords)) {
                        roomPositions.put(machine.coords, legacyRoomOrigin(machine.coords));
                    }
                    CubeTools.generateCube(machine);
                    roomSizes.put(machine.coords, machine.meta);
                    setRoomOwnerIfAbsent(machine.coords, player);
                    ChunkLoadingTools.forceChunkLoad(machine.coords);
                    markDirty();
                } catch (RuntimeException e) {
                    LogHelper.error("Could not rebuild room " + machine.coords + ": " + e);
                    return -1;
                }
            }
            CubeTools.removeLegacyInterfaces(machine.coords, getRoomSize(machine.coords));
            setRoomOwnerIfAbsent(machine.coords, player);
            return machine.coords;
        }

        int coord = nextCoord;
        while (roomSizes.containsKey(coord)) {
            coord++;
        }

        machine.coords = coord;
        try {
            roomPositions.put(coord, allocateRoomPosition());
            CubeTools.generateCube(machine);
            roomSizes.put(coord, machine.meta);
            setRoomOwnerIfAbsent(coord, player);
            nextCoord = coord + 1;
            ChunkLoadingTools.forceChunkLoad(coord);
            machine.markDirty();
            markDirty();
            return coord;
        } catch (RuntimeException e) {
            // Do not leave a machine pointing at a room that was never recorded.
            roomSizes.remove(coord);
            roomPositions.remove(coord);
            machine.coords = -1;
            machine.markDirty();
            LogHelper.error("Could not create room " + coord + ": " + e);
            return -1;
        }
    }

    /**
     * Removes a non-upgraded room's metadata. The caller is responsible for removing shared storages and any
     * remaining world contents.
     */
    public void removeRoom(int coord) {
        if (coord < 0) {
            return;
        }

        roomSizes.remove(coord);
        spawnPoints.remove(coord);
        roomOwners.remove(coord);
        roomOwnerNames.remove(coord);
        roomLocks.remove(coord);
        roomAllowlists.remove(coord);
        roomPositions.remove(coord);
        redstoneTunnels.remove(coord);
        tunnels.remove(coord);
        euCableHandoffs.remove(coord);
        Iterator<Map.Entry<UUID, Integer>> beds = bedLocations.entrySet()
            .iterator();
        while (beds.hasNext()) {
            if (beds.next()
                .getValue()
                .intValue() == coord) {
                beds.remove();
            }
        }
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        dataVersion = nbt.hasKey("dataVersion") ? nbt.getInteger("dataVersion") : 0;
        nextCoord = nbt.getInteger("nextMachineCoord");
        if (nextCoord < 0) {
            nextCoord = 0;
        }

        if (nbt.hasKey("spawnpoints")) {
            spawnPoints.clear();
            NBTTagList tagList = nbt.getTagList("spawnpoints", 10);
            for (int i = 0; i < tagList.tagCount(); i++) {
                NBTTagCompound tag = tagList.getCompoundTagAt(i);
                int coords = tag.getInteger("coords");
                double[] positions = new double[] { tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"),
                    tag.getDouble("yaw"), tag.getDouble("pitch") };

                spawnPoints.put(coords, positions);
            }
        }

        if (nbt.hasKey("roomsizes")) {
            roomSizes.clear();
            NBTTagList tagList = nbt.getTagList("roomsizes", 10);
            for (int i = 0; i < tagList.tagCount(); i++) {
                NBTTagCompound tag = tagList.getCompoundTagAt(i);
                int coords = tag.getInteger("coords");
                int size = tag.getInteger("size");

                roomSizes.put(coords, size);
            }
        }

        roomPositions.clear();
        if (nbt.hasKey("roompositions")) {
            NBTTagList tagList = nbt.getTagList("roompositions", 10);
            for (int i = 0; i < tagList.tagCount(); i++) {
                NBTTagCompound tag = tagList.getCompoundTagAt(i);
                roomPositions.put(
                    tag.getInteger("id"),
                    new ChunkCoordinates(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z")));
            }
        }
        for (int coord : roomSizes.keySet()) {
            if (!roomPositions.containsKey(coord)) {
                roomPositions.put(coord, legacyRoomOrigin(coord));
            }
        }

        roomOwners.clear();
        roomOwnerNames.clear();
        roomLocks.clear();
        roomAllowlists.clear();
        bedLocations.clear();
        redstoneTunnels.clear();
        tunnels.clear();
        euCableHandoffs.clear();
        if (nbt.hasKey("eucablehandoffs")) {
            NBTTagList handoffList = nbt.getTagList("eucablehandoffs", 10);
            for (int i = 0; i < handoffList.tagCount(); i++) {
                NBTTagCompound tag = handoffList.getCompoundTagAt(i);
                setEUHandoff(
                    tag.getInteger("coords"),
                    tag.getInteger("side"),
                    tag.getDouble("inside"),
                    tag.getDouble("outside"));
            }
        }
        if (nbt.hasKey("tunnels")) {
            NBTTagList tunnelList = nbt.getTagList("tunnels", 10);
            for (int i = 0; i < tunnelList.tagCount(); i++) {
                NBTTagCompound tag = tunnelList.getCompoundTagAt(i);
                setTunnel(
                    tag.getInteger("coords"),
                    tag.getInteger("side"),
                    tag.getInteger("x"),
                    tag.getInteger("y"),
                    tag.getInteger("z"));
            }
        }
        if (nbt.hasKey("redstonetunnels")) {
            NBTTagList tunnelList = nbt.getTagList("redstonetunnels", 10);
            for (int i = 0; i < tunnelList.tagCount(); i++) {
                NBTTagCompound tag = tunnelList.getCompoundTagAt(i);
                setRedstoneTunnel(
                    tag.getInteger("coords"),
                    tag.getInteger("side"),
                    tag.getInteger("x"),
                    tag.getInteger("y"),
                    tag.getInteger("z"));
            }
        }
        if (nbt.hasKey("bedLocations")) {
            NBTTagList tagList = nbt.getTagList("bedLocations", 10);
            for (int i = 0; i < tagList.tagCount(); i++) {
                NBTTagCompound tag = tagList.getCompoundTagAt(i);
                bedLocations.put(new UUID(tag.getLong("uuidMost"), tag.getLong("uuidLeast")), tag.getInteger("coords"));
            }
        }

        if (nbt.hasKey("roomaccess")) {
            NBTTagList tagList = nbt.getTagList("roomaccess", 10);
            for (int i = 0; i < tagList.tagCount(); i++) {
                NBTTagCompound tag = tagList.getCompoundTagAt(i);
                int coords = tag.getInteger("coords");
                if (tag.hasKey("ownerMost") && tag.hasKey("ownerLeast")) {
                    roomOwners.put(coords, new UUID(tag.getLong("ownerMost"), tag.getLong("ownerLeast")));
                    roomOwnerNames.put(coords, tag.getString("ownerName"));
                }
                if (tag.getBoolean("locked")) {
                    roomLocks.put(coords, Boolean.TRUE);
                }
                if (tag.hasKey("allowlist") || tag.hasKey("whitelist")) {
                    HashMap<UUID, String> allowlist = new HashMap<UUID, String>();
                    NBTTagList allowlistTag = tag.getTagList(tag.hasKey("allowlist") ? "allowlist" : "whitelist", 10);
                    for (int j = 0; j < allowlistTag.tagCount(); j++) {
                        NBTTagCompound entry = allowlistTag.getCompoundTagAt(j);
                        allowlist.put(
                            new UUID(entry.getLong("uuidMost"), entry.getLong("uuidLeast")),
                            entry.getString("name"));
                    }
                    roomAllowlists.put(coords, allowlist);
                }
            }
        }

        int maxCoord = -1;
        for (int coord : roomSizes.keySet()) {
            if (coord > maxCoord) {
                maxCoord = coord;
            }
        }
        if (nextCoord <= maxCoord) {
            nextCoord = maxCoord + 1;
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setInteger("dataVersion", DATA_VERSION);
        nbt.setInteger("nextMachineCoord", nextCoord);

        NBTTagList sizeList = new NBTTagList();
        Iterator sizeIterator = roomSizes.keySet()
            .iterator();
        while (sizeIterator.hasNext()) {
            int coords = (Integer) sizeIterator.next();
            int size = roomSizes.get(coords);

            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("coords", coords);
            tag.setInteger("size", size);
            sizeList.appendTag(tag);
        }
        nbt.setTag("roomsizes", sizeList);

        NBTTagList tagList = new NBTTagList();
        Iterator sp = spawnPoints.keySet()
            .iterator();
        while (sp.hasNext()) {
            int coords = (Integer) sp.next();
            double[] positions = spawnPoints.get(coords);

            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("coords", coords);
            tag.setDouble("x", positions[0]);
            tag.setDouble("y", positions[1]);
            tag.setDouble("z", positions[2]);
            if (positions.length == 5) {
                tag.setDouble("yaw", positions[3]);
                tag.setDouble("pitch", positions[4]);
            }

            tagList.appendTag(tag);
        }

        nbt.setTag("spawnpoints", tagList);

        NBTTagList positionList = new NBTTagList();
        for (Map.Entry<Integer, ChunkCoordinates> entry : roomPositions.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("id", entry.getKey());
            tag.setInteger("x", entry.getValue().posX);
            tag.setInteger("y", entry.getValue().posY);
            tag.setInteger("z", entry.getValue().posZ);
            positionList.appendTag(tag);
        }
        nbt.setTag("roompositions", positionList);

        NBTTagList accessList = new NBTTagList();
        for (int coords : roomSizes.keySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("coords", coords);

            UUID owner = roomOwners.get(coords);
            if (owner != null) {
                tag.setLong("ownerMost", owner.getMostSignificantBits());
                tag.setLong("ownerLeast", owner.getLeastSignificantBits());
                String ownerName = roomOwnerNames.get(coords);
                tag.setString("ownerName", ownerName == null ? "" : ownerName);
            }
            if (isLocked(coords)) {
                tag.setBoolean("locked", true);
            }

            HashMap<UUID, String> allowlist = roomAllowlists.get(coords);
            if (allowlist != null && !allowlist.isEmpty()) {
                NBTTagList allowlistTag = new NBTTagList();
                for (Map.Entry<UUID, String> entry : allowlist.entrySet()) {
                    NBTTagCompound allowlistEntry = new NBTTagCompound();
                    allowlistEntry.setLong(
                        "uuidMost",
                        entry.getKey()
                            .getMostSignificantBits());
                    allowlistEntry.setLong(
                        "uuidLeast",
                        entry.getKey()
                            .getLeastSignificantBits());
                    allowlistEntry.setString("name", entry.getValue());
                    allowlistTag.appendTag(allowlistEntry);
                }
                tag.setTag("allowlist", allowlistTag);
            }

            if (tag.hasKey("ownerMost") || tag.getBoolean("locked") || tag.hasKey("allowlist")) {
                accessList.appendTag(tag);
            }
        }
        nbt.setTag("roomaccess", accessList);

        NBTTagList bedList = new NBTTagList();
        for (Map.Entry<UUID, Integer> entry : bedLocations.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setLong(
                "uuidMost",
                entry.getKey()
                    .getMostSignificantBits());
            tag.setLong(
                "uuidLeast",
                entry.getKey()
                    .getLeastSignificantBits());
            tag.setInteger("coords", entry.getValue());
            bedList.appendTag(tag);
        }
        nbt.setTag("bedLocations", bedList);

        NBTTagList redstoneTunnelList = new NBTTagList();
        for (Map.Entry<Integer, HashMap<Integer, ChunkCoordinates>> roomEntry : redstoneTunnels.entrySet()) {
            for (Map.Entry<Integer, ChunkCoordinates> sideEntry : roomEntry.getValue()
                .entrySet()) {
                NBTTagCompound tag = new NBTTagCompound();
                ChunkCoordinates pos = sideEntry.getValue();
                tag.setInteger("coords", roomEntry.getKey());
                tag.setInteger("side", sideEntry.getKey());
                tag.setInteger("x", pos.posX);
                tag.setInteger("y", pos.posY);
                tag.setInteger("z", pos.posZ);
                redstoneTunnelList.appendTag(tag);
            }
        }
        nbt.setTag("redstonetunnels", redstoneTunnelList);

        NBTTagList tunnelList = new NBTTagList();
        for (Map.Entry<Integer, HashMap<Integer, ChunkCoordinates>> roomEntry : tunnels.entrySet()) {
            for (Map.Entry<Integer, ChunkCoordinates> sideEntry : roomEntry.getValue()
                .entrySet()) {
                NBTTagCompound tag = new NBTTagCompound();
                ChunkCoordinates pos = sideEntry.getValue();
                tag.setInteger("coords", roomEntry.getKey());
                tag.setInteger("side", sideEntry.getKey());
                tag.setInteger("x", pos.posX);
                tag.setInteger("y", pos.posY);
                tag.setInteger("z", pos.posZ);
                tunnelList.appendTag(tag);
            }
        }
        nbt.setTag("tunnels", tunnelList);

        NBTTagList handoffList = new NBTTagList();
        for (Map.Entry<Integer, HashMap<Integer, double[]>> roomEntry : euCableHandoffs.entrySet()) {
            for (Map.Entry<Integer, double[]> sideEntry : roomEntry.getValue()
                .entrySet()) {
                NBTTagCompound tag = new NBTTagCompound();
                double[] handoff = sideEntry.getValue();
                tag.setInteger("coords", roomEntry.getKey());
                tag.setInteger("side", sideEntry.getKey());
                tag.setDouble("inside", handoff[0]);
                tag.setDouble("outside", handoff[1]);
                handoffList.appendTag(tag);
            }
        }
        nbt.setTag("eucablehandoffs", handoffList);
    }

    private double[] getEUHandoff(int coord, int side) {
        HashMap<Integer, double[]> sides = euCableHandoffs.get(coord);
        if (sides == null) {
            sides = new HashMap<Integer, double[]>();
            euCableHandoffs.put(coord, sides);
        }
        double[] handoff = sides.get(side);
        if (handoff == null) {
            handoff = new double[2];
            sides.put(side, handoff);
        }
        return handoff;
    }

    public double receiveEUToInside(int coord, int side, double amount) {
        return receiveEUHandoff(coord, side, 0, amount);
    }

    public double receiveEUToOutside(int coord, int side, double amount) {
        return receiveEUHandoff(coord, side, 1, amount);
    }

    public double getEUToInside(int coord, int side) {
        HashMap<Integer, double[]> sides = euCableHandoffs.get(coord);
        double[] handoff = sides == null ? null : sides.get(side);
        return handoff == null ? 0.0D : handoff[0];
    }

    public double getEUToOutside(int coord, int side) {
        HashMap<Integer, double[]> sides = euCableHandoffs.get(coord);
        double[] handoff = sides == null ? null : sides.get(side);
        return handoff == null ? 0.0D : handoff[1];
    }

    public double extractEUToInside(int coord, int side, double amount) {
        return extractEUHandoff(coord, side, 0, amount);
    }

    public double extractEUToOutside(int coord, int side, double amount) {
        return extractEUHandoff(coord, side, 1, amount);
    }

    private double receiveEUHandoff(int coord, int side, int index, double amount) {
        if (coord < 0 || side < 0 || side >= 6 || amount <= 0.0D) {
            return 0.0D;
        }
        double[] handoff = getEUHandoff(coord, side);
        double received = Math.min(amount, Math.max(0.0D, ConfigurationHandler.capacityEU - handoff[index]));
        if (received > 0.0D) {
            handoff[index] += received;
            markDirty();
        }
        return received;
    }

    private double extractEUHandoff(int coord, int side, int index, double amount) {
        if (coord < 0 || side < 0 || side >= 6 || amount <= 0.0D) {
            return 0.0D;
        }
        HashMap<Integer, double[]> sides = euCableHandoffs.get(coord);
        double[] handoff = sides == null ? null : sides.get(side);
        if (handoff == null) {
            return 0.0D;
        }
        double extracted = Math.min(amount, handoff[index]);
        if (extracted > 0.0D) {
            handoff[index] -= extracted;
            markDirty();
        }
        return extracted;
    }

    private void setEUHandoff(int coord, int side, double inside, double outside) {
        if (coord < 0 || side < 0 || side >= 6) {
            return;
        }
        double[] handoff = getEUHandoff(coord, side);
        handoff[0] = Math.max(0.0D, inside);
        handoff[1] = Math.max(0.0D, outside);
    }

    public void setTunnel(int coord, int side, int x, int y, int z) {
        if (coord < 0 || side < 0 || side > 5) {
            return;
        }

        HashMap<Integer, ChunkCoordinates> sides = tunnels.get(coord);
        if (sides == null) {
            sides = new HashMap<Integer, ChunkCoordinates>();
            tunnels.put(coord, sides);
        }
        sides.put(side, new ChunkCoordinates(x, y, z));
        markDirty();
    }

    public ChunkCoordinates getTunnel(int coord, int side) {
        HashMap<Integer, ChunkCoordinates> sides = tunnels.get(coord);
        return sides == null ? null : sides.get(side);
    }

    public void removeTunnel(int coord, int side) {
        HashMap<Integer, ChunkCoordinates> sides = tunnels.get(coord);
        if (sides == null) {
            return;
        }
        sides.remove(side);
        if (sides.isEmpty()) {
            tunnels.remove(coord);
        }
        markDirty();
    }

    public void setRedstoneTunnel(int coord, int side, int x, int y, int z) {
        if (coord < 0 || side < 0 || side > 5) {
            return;
        }

        HashMap<Integer, ChunkCoordinates> sides = redstoneTunnels.get(coord);
        if (sides == null) {
            sides = new HashMap<Integer, ChunkCoordinates>();
            redstoneTunnels.put(coord, sides);
        }
        sides.put(side, new ChunkCoordinates(x, y, z));
        markDirty();
    }

    public ChunkCoordinates getRedstoneTunnel(int coord, int side) {
        HashMap<Integer, ChunkCoordinates> sides = redstoneTunnels.get(coord);
        return sides == null ? null : sides.get(side);
    }

    public void removeRedstoneTunnel(int coord, int side) {
        HashMap<Integer, ChunkCoordinates> sides = redstoneTunnels.get(coord);
        if (sides == null) {
            return;
        }

        sides.remove(side);
        if (sides.isEmpty()) {
            redstoneTunnels.remove(coord);
        }
        markDirty();
    }

    public World getWorld() {
        return this.worldObj;
    }

    public void setWorld(World world) {
        this.worldObj = world;
    }

    public boolean hasRoomOwner(int coord) {
        return roomOwners.containsKey(coord);
    }

    public UUID getRoomOwner(int coord) {
        return roomOwners.get(coord);
    }

    public String getRoomOwnerName(int coord) {
        return roomOwnerNames.get(coord);
    }

    public void setRoomOwnerIfAbsent(int coord, EntityPlayer player) {
        if (coord < 0 || player == null || roomOwners.containsKey(coord)) {
            return;
        }

        roomOwners.put(coord, player.getUniqueID());
        roomOwnerNames.put(coord, player.getCommandSenderName());
        markDirty();
    }

    public boolean isLocked(int coord) {
        Boolean locked = roomLocks.get(coord);
        return locked != null && locked.booleanValue();
    }

    public void setLocked(int coord, boolean locked) {
        if (coord < 0) {
            return;
        }

        roomLocks.put(coord, Boolean.valueOf(locked));
        markDirty();
    }

    public boolean canAccess(int coord, EntityPlayer player) {
        if (coord < 0 || !roomSizes.containsKey(coord) || !isLocked(coord)) {
            return true;
        }
        if (player == null || !roomOwners.containsKey(coord)) {
            return !roomOwners.containsKey(coord);
        }
        return canAccess(coord, player.getUniqueID());
    }

    public boolean canAccess(int coord, UUID playerId) {
        if (coord < 0 || !roomSizes.containsKey(coord) || !isLocked(coord) || !roomOwners.containsKey(coord)) {
            return true;
        }
        if (playerId == null) {
            return false;
        }
        if (playerId.equals(roomOwners.get(coord))) {
            return true;
        }
        HashMap<UUID, String> allowlist = roomAllowlists.get(coord);
        return allowlist != null && allowlist.containsKey(playerId);
    }

    public Map<UUID, String> getAllowlist(int coord) {
        HashMap<UUID, String> allowlist = roomAllowlists.get(coord);
        if (allowlist == null) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(allowlist);
    }

    public boolean addAllowlist(int coord, UUID playerId, String playerName) {
        if (coord < 0 || playerId == null) {
            return false;
        }
        HashMap<UUID, String> allowlist = roomAllowlists.get(coord);
        if (allowlist == null) {
            allowlist = new HashMap<UUID, String>();
            roomAllowlists.put(coord, allowlist);
        }
        allowlist.put(playerId, playerName == null ? "" : playerName);
        markDirty();
        return true;
    }

    public boolean removeAllowlist(int coord, UUID playerId) {
        HashMap<UUID, String> allowlist = roomAllowlists.get(coord);
        if (allowlist == null || playerId == null) {
            return false;
        }
        boolean removed = allowlist.remove(playerId) != null;
        if (allowlist.isEmpty()) {
            roomAllowlists.remove(coord);
        }
        if (removed) {
            markDirty();
        }
        return removed;
    }

    public void setBedLocation(EntityPlayer player) {
        if (player == null) {
            return;
        }
        int coord = PlayerUtils.getPlayerCoords(player);
        if (coord < 0 || !roomSizes.containsKey(coord)) {
            return;
        }
        bedLocations.put(player.getUniqueID(), coord);
        markDirty();
    }

    public int getBedLocation(EntityPlayer player) {
        if (player == null) {
            return -1;
        }
        Integer coord = bedLocations.get(player.getUniqueID());
        return coord == null ? -1 : coord.intValue();
    }

    public int getRoomCount() {
        return roomSizes.size();
    }

    public Set<Integer> getRoomIds() {
        return Collections.unmodifiableSet(new HashSet<Integer>(roomSizes.keySet()));
    }

    public ChunkCoordinates getRoomOrigin(int coord) {
        ChunkCoordinates origin = roomPositions.get(coord);
        return origin == null ? legacyRoomOrigin(coord) : origin;
    }

    public int getRoomIdAt(int x, int y, int z) {
        for (int coord : roomSizes.keySet()) {
            int size = Reference.getBoxSize(roomSizes.get(coord));
            ChunkCoordinates origin = getRoomOrigin(coord);
            if (x >= origin.posX && x <= origin.posX + size
                && y >= origin.posY
                && y <= origin.posY + size
                && z >= origin.posZ
                && z <= origin.posZ + size) {
                return coord;
            }
        }
        return -1;
    }

    ChunkCoordinates allocateRoomPosition() {
        HashSet<Integer> usedX = new HashSet<Integer>();
        for (ChunkCoordinates origin : roomPositions.values()) {
            usedX.add(origin.posX);
        }

        int x = 0;
        while (usedX.contains(x)) {
            x += ConfigurationHandler.cubeDistance;
        }
        return new ChunkCoordinates(x, 40, 0);
    }

    private static ChunkCoordinates legacyRoomOrigin(int coord) {
        return new ChunkCoordinates(coord * ConfigurationHandler.cubeDistance, 40, 0);
    }

    public static void setClientRoomPositions(Map<Integer, ChunkCoordinates> positions, Map<Integer, Integer> sizes) {
        clientRoomPositions = new HashMap<Integer, ChunkCoordinates>(positions);
        clientRoomSizes = new HashMap<Integer, Integer>(sizes);
    }

    public static ChunkCoordinates getClientRoomOrigin(int coord) {
        ChunkCoordinates origin = clientRoomPositions.get(coord);
        return origin == null ? legacyRoomOrigin(coord) : origin;
    }

    public static int getClientRoomIdAt(int x, int y, int z) {
        for (Map.Entry<Integer, ChunkCoordinates> entry : clientRoomPositions.entrySet()) {
            ChunkCoordinates origin = entry.getValue();
            Integer roomSize = clientRoomSizes.get(entry.getKey());
            int size = Reference.getBoxSize(roomSize == null ? 2 : roomSize.intValue());
            if (x >= origin.posX && x <= origin.posX + size
                && y >= origin.posY
                && y <= origin.posY + size
                && z >= origin.posZ
                && z <= origin.posZ + size) {
                return entry.getKey();
            }
        }
        return -1;
    }

    public Map<Integer, ChunkCoordinates> getRoomPositions() {
        return Collections.unmodifiableMap(roomPositions);
    }

    public Map<Integer, Integer> getRoomSizes() {
        return Collections.unmodifiableMap(roomSizes);
    }

    public void broadcastRoomPositions() {
        PacketHandler.INSTANCE.sendToAll(new MessageMachinePositions(getRoomPositions(), getRoomSizes()));
    }

    public int getRoomSize(int coord) {
        Integer size = roomSizes.get(coord);
        return size == null ? -1 : size;
    }

    public boolean hasRoomSize(int coord) {
        return roomSizes.containsKey(coord);
    }

}
