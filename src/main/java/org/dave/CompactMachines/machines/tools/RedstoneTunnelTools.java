package org.dave.CompactMachines.machines.tools;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;
import org.dave.CompactMachines.utility.WorldCoords;

/**
 * Server-side redstone bridge between a room-side universal tunnel and the overworld machine block.
 */
public final class RedstoneTunnelTools {

    private RedstoneTunnelTools() {}

    public static int getOutsideSignal(int coord, int side) {
        WorldCoords machine = getMachine(coord);
        if (machine == null) {
            return 0;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(side);
        World world = machine.getWorld();
        if (world == null) {
            return 0;
        }

        return getPower(
            world,
            machine.x + direction.offsetX,
            machine.y + direction.offsetY,
            machine.z + direction.offsetZ,
            direction);
    }

    public static int getInsideSignal(int coord, int side, ChunkCoordinates tunnelPos) {
        WorldServer world = machineWorld();
        if (world == null || tunnelPos == null) {
            return 0;
        }

        // Read every adjacent face. The tunnel sits in a wall, so only the room-facing side should normally carry
        // redstone; scanning all six keeps this working if a legacy/rotated mapping has the face field reversed.
        int power = 0;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            power = Math.max(
                power,
                getPower(
                    world,
                    tunnelPos.posX + direction.offsetX,
                    tunnelPos.posY + direction.offsetY,
                    tunnelPos.posZ + direction.offsetZ,
                    direction));
        }
        return power;
    }

    public static void notifyMachineNeighbors(int coord) {
        if (CompactMachines.instance == null || CompactMachines.instance.entangleRegistry == null) {
            return;
        }

        Map<Integer, WorldCoords> machines = CompactMachines.instance.entangleRegistry.getMachinesForCoord(coord);
        if (machines == null) {
            return;
        }

        for (WorldCoords machine : machines.values()) {
            World world = machine.getWorld();
            if (world != null) {
                world.notifyBlocksOfNeighborChange(machine.x, machine.y, machine.z, ModBlocks.machine);
            }
        }
    }

    public static void notifyTunnels(int coord) {
        MachineSaveData data = CompactMachines.instance == null ? null : CompactMachines.instance.machineHandler;
        WorldServer world = machineWorld();
        if (data == null || world == null) {
            return;
        }

        for (int side = 0; side < 6; side++) {
            ChunkCoordinates pos = data.getTunnel(coord, side);
            if (pos != null) {
                world.notifyBlocksOfNeighborChange(
                    pos.posX,
                    pos.posY,
                    pos.posZ,
                    world.getBlock(pos.posX, pos.posY, pos.posZ));
            }
        }
    }

    public static TileEntityTunnel getTunnel(int coord, int side) {
        MachineSaveData data = CompactMachines.instance == null ? null : CompactMachines.instance.machineHandler;
        WorldServer world = machineWorld();
        if (data == null || world == null) {
            return null;
        }

        ChunkCoordinates pos = data.getTunnel(coord, side);
        TileEntity tile = pos == null ? null : world.getTileEntity(pos.posX, pos.posY, pos.posZ);
        return tile instanceof TileEntityTunnel ? (TileEntityTunnel) tile : null;
    }

    private static WorldCoords getMachine(int coord) {
        if (CompactMachines.instance == null || CompactMachines.instance.entangleRegistry == null) {
            return null;
        }

        Map<Integer, WorldCoords> machines = CompactMachines.instance.entangleRegistry.getMachinesForCoord(coord);
        if (machines == null) {
            return null;
        }

        for (WorldCoords machine : machines.values()) {
            World world = machine.getWorld();
            if (world != null && world.getTileEntity(machine.x, machine.y, machine.z) instanceof TileEntityMachine) {
                return machine;
            }
        }
        return null;
    }

    private static WorldServer machineWorld() {
        MinecraftServer server = MinecraftServer.getServer();
        return server == null ? null : server.worldServerForDimension(ConfigurationHandler.dimensionId);
    }

    private static int getPower(World world, int x, int y, int z, ForgeDirection toward) {
        Block block = world.getBlock(x, y, z);
        if (block == null || block.isAir(world, x, y, z)) {
            return 0;
        }

        return Math.max(
            world.getIndirectPowerLevelTo(x, y, z, toward.ordinal()),
            world.isBlockProvidingPowerTo(x, y, z, toward.ordinal()));
    }
}
