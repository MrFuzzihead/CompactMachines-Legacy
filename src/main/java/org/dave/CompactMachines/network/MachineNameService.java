package org.dave.CompactMachines.network;

import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.machines.EntangleRegistry;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.utility.WorldCoords;

/** Validates and applies machine-name changes on the server thread. */
public final class MachineNameService {

    private static final int MAX_NAME_LENGTH = 32;

    private MachineNameService() {}

    public static void apply(EntityPlayerMP player, int roomId, String requestedName) {
        MachineSaveData data = CompactMachines.instance == null ? null : CompactMachines.instance.machineHandler;
        if (data == null || !data.hasRoomSize(roomId)) {
            sendMessage(player, "gui.cm:machine.access.noroom");
            return;
        }
        if (!MachineAccessService.canManage(data, player, roomId)) {
            sendMessage(player, "command.cm.machines.notowner");
            return;
        }

        TileEntityMachine machine = findMachine(roomId);
        if (machine == null) {
            sendMessage(player, "gui.cm:machine.access.noroom");
            return;
        }

        String name = requestedName == null ? "" : requestedName.trim();
        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(0, MAX_NAME_LENGTH);
        }

        machine.setCustomName(name);
        machine.markDirty();
        World world = machine.getWorldObj();
        if (world != null) {
            world.markBlockForUpdate(machine.xCoord, machine.yCoord, machine.zCoord);
        }
        sendMessage(player, "gui.cm:machine.rename.success");
    }

    private static void sendMessage(EntityPlayerMP player, String key) {
        if (player.playerNetServerHandler != null) {
            player.addChatMessage(new ChatComponentTranslation(key));
        }
    }

    private static TileEntityMachine findMachine(int roomId) {
        EntangleRegistry registry = CompactMachines.instance == null ? null : CompactMachines.instance.entangleRegistry;
        if (registry == null) {
            return null;
        }

        Map<Integer, WorldCoords> machines = registry.getMachinesForCoord(roomId);
        if (machines == null || machines.isEmpty()) {
            return null;
        }

        WorldCoords position = machines.values()
            .iterator()
            .next();
        World world = position.getWorld();
        if (world == null) {
            return null;
        }

        TileEntity tile = world.getTileEntity(position.x, position.y, position.z);
        return tile instanceof TileEntityMachine ? (TileEntityMachine) tile : null;
    }
}
