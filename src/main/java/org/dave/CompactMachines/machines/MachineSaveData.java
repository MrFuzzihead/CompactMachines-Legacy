package org.dave.CompactMachines.machines;

import java.util.HashMap;
import java.util.Iterator;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.tools.ChunkLoadingTools;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.utility.LogHelper;
import org.dave.CompactMachines.utility.PlayerUtils;

public class MachineSaveData extends WorldSavedData {

    public static final int DATA_VERSION = 1;

    int nextCoord;
    int dataVersion = DATA_VERSION;
    private World worldObj;

    HashMap<Integer, double[]> spawnPoints = new HashMap<Integer, double[]>();
    HashMap<Integer, Integer> roomSizes = new HashMap<Integer, Integer>();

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
        double[] destination = new double[] { coord * ConfigurationHandler.cubeDistance + 1.5, 42, 1.5 };
        if (spawnPoints.containsKey(coord)) {
            destination = spawnPoints.get(coord);
        } else if (roomSizes.containsKey(coord)) {
            int size = Reference.getBoxSize(roomSizes.get(coord));

            destination = new double[] { coord * ConfigurationHandler.cubeDistance + 0.5 + size / 2, 42,
                0.5 + size / 2 };
        }

        return destination;
    }

    public int createOrGetChunk(TileEntityMachine machine) {
        if (machine.coords >= 0) {
            if (!roomSizes.containsKey(machine.coords)) {
                // A restored/commanded machine can point at a room whose metadata was lost. Rebuild the room around
                // the existing id rather than leaving the player in a void or reusing the id for another machine.
                try {
                    CubeTools.generateCube(machine);
                    roomSizes.put(machine.coords, machine.meta);
                    ChunkLoadingTools.forceChunkLoad(machine.coords);
                    markDirty();
                } catch (RuntimeException e) {
                    LogHelper.error("Could not rebuild room " + machine.coords + ": " + e);
                    return -1;
                }
            }
            return machine.coords;
        }

        int coord = nextCoord;
        while (roomSizes.containsKey(coord)) {
            coord++;
        }

        machine.coords = coord;
        try {
            CubeTools.generateCube(machine);
            roomSizes.put(coord, machine.meta);
            nextCoord = coord + 1;
            ChunkLoadingTools.forceChunkLoad(coord);
            machine.markDirty();
            markDirty();
            return coord;
        } catch (RuntimeException e) {
            // Do not leave a machine pointing at a room that was never recorded.
            roomSizes.remove(coord);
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
    }

    public World getWorld() {
        return this.worldObj;
    }

    public void setWorld(World world) {
        this.worldObj = world;
    }

    public int getRoomSize(int coord) {
        Integer size = roomSizes.get(coord);
        return size == null ? -1 : size;
    }

    public boolean hasRoomSize(int coord) {
        return roomSizes.containsKey(coord);
    }

}
