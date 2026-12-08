package org.dave.CompactMachines.network;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.utility.WorldCoords;

/**
 * Captures the visible top surface of a room for the machine GUI preview.
 */
public final class MachinePreviewService {

    private MachinePreviewService() {}

    public static void send(EntityPlayerMP player, int roomId) {
        MachineSaveData data = CompactMachines.instance == null ? null : CompactMachines.instance.machineHandler;
        if (data == null || !data.hasRoomSize(roomId)
            || !data.canAccess(roomId, player)
            || !isNearMachine(player, roomId)) {
            PacketHandler.INSTANCE.sendTo(new MessageMachinePreviewResponse(roomId, 0, null), player);
            return;
        }

        WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(ConfigurationHandler.dimensionId);
        if (world == null) {
            PacketHandler.INSTANCE.sendTo(new MessageMachinePreviewResponse(roomId, 0, null), player);
            return;
        }

        int size = Reference.getBoxSize(data.getRoomSize(roomId));
        ChunkCoordinates origin = data.getRoomOrigin(roomId);
        int[] cells = new int[size * size * size];
        Arrays.fill(cells, -1);

        for (int y = 0; y < size; y++) {
            for (int x = 1; x < size; x++) {
                for (int z = 1; z < size; z++) {
                    net.minecraft.block.Block block = world.getBlock(origin.posX + x, origin.posY + y, origin.posZ + z);
                    if (block == null || block == Blocks.air
                        || block.isAir(world, origin.posX + x, origin.posY + y, origin.posZ + z)) {
                        continue;
                    }

                    int index = (y * size + z) * size + x;
                    int blockId = net.minecraft.block.Block.getIdFromBlock(block) & 0xFFFF;
                    int metadata = world.getBlockMetadata(origin.posX + x, origin.posY + y, origin.posZ + z) & 0xFF;
                    cells[index] = blockId | (metadata << 16) | (y << 24);
                }
            }
        }

        List<Integer> tilePositions = new ArrayList<Integer>();
        List<String> tileTypes = new ArrayList<String>();
        for (TileEntity tile : world.loadedTileEntityList) {
            int x = tile.xCoord - origin.posX;
            int y = tile.yCoord - origin.posY;
            int z = tile.zCoord - origin.posZ;
            if (x > 0 && x < size && y >= 0 && y < size && z > 0 && z < size && tilePositions.size() < 768) {
                tilePositions.add(x);
                tilePositions.add(y);
                tilePositions.add(z);
                tileTypes.add(
                    tile.getClass()
                        .getSimpleName());
            }
        }

        List<Integer> entityPositions = new ArrayList<Integer>();
        List<String> entityTypes = new ArrayList<String>();
        for (Entity entity : world.loadedEntityList) {
            int x = MathHelper.floor_double(entity.posX) - origin.posX;
            int y = MathHelper.floor_double(entity.posY) - origin.posY;
            int z = MathHelper.floor_double(entity.posZ) - origin.posZ;
            if (x > 0 && x < size && y >= 0 && y < size && z > 0 && z < size && entityPositions.size() < 768) {
                entityPositions.add(x);
                entityPositions.add(y);
                entityPositions.add(z);
                String name = EntityList.getEntityString(entity);
                entityTypes.add(
                    name == null ? entity.getClass()
                        .getSimpleName() : name);
            }
        }

        PacketHandler.INSTANCE.sendTo(
            new MessageMachinePreviewResponse(
                roomId,
                size,
                cells,
                toIntArray(tilePositions),
                tileTypes.toArray(new String[0]),
                toIntArray(entityPositions),
                entityTypes.toArray(new String[0])),
            player);
    }

    private static int[] toIntArray(List<Integer> values) {
        int[] result = new int[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    private static boolean isNearMachine(EntityPlayerMP player, int roomId) {
        if (CompactMachines.instance == null || CompactMachines.instance.entangleRegistry == null) {
            return false;
        }

        Map<Integer, WorldCoords> machines = CompactMachines.instance.entangleRegistry.getMachinesForCoord(roomId);
        if (machines == null) {
            return false;
        }

        for (WorldCoords machine : machines.values()) {
            if (machine.getWorld() == player.worldObj
                && player.getDistanceSq(machine.x + 0.5D, machine.y + 0.5D, machine.z + 0.5D) <= 64.0D) {
                return true;
            }
        }
        return false;
    }
}
