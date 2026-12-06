package org.dave.CompactMachines.network;

import java.util.Arrays;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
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

        PacketHandler.INSTANCE.sendTo(new MessageMachinePreviewResponse(roomId, size, cells), player);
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
