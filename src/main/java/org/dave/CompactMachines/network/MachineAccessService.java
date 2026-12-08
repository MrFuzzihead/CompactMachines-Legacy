package org.dave.CompactMachines.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.utility.PlayerUtils;

public final class MachineAccessService {

    private MachineAccessService() {}

    public static void send(EntityPlayerMP player, int roomId) {
        MachineSaveData data = CompactMachines.instance.machineHandler;
        if (data == null || !data.hasRoomSize(roomId)) {
            sendResponse(
                player,
                roomId,
                "",
                false,
                false,
                "gui.cm:machine.access.noroom",
                Collections.<String>emptyList());
            return;
        }
        if (!data.canAccess(roomId, player)) {
            sendResponse(
                player,
                roomId,
                data.getRoomOwnerName(roomId),
                data.isLocked(roomId),
                false,
                "command.cm.machines.noaccess",
                Collections.<String>emptyList());
            return;
        }

        List<String> allowlist = new ArrayList<String>(
            data.getAllowlist(roomId)
                .values());
        Collections.sort(allowlist);
        sendResponse(
            player,
            roomId,
            data.getRoomOwnerName(roomId),
            data.isLocked(roomId),
            canManage(data, player, roomId),
            "",
            allowlist);
    }

    public static void apply(EntityPlayerMP player, int roomId, int action, String name) {
        MachineSaveData data = CompactMachines.instance.machineHandler;
        if (data == null || !data.hasRoomSize(roomId)) {
            send(player, roomId);
            return;
        }
        if (!canManage(data, player, roomId)) {
            sendResponse(
                player,
                roomId,
                data.getRoomOwnerName(roomId),
                data.isLocked(roomId),
                false,
                "command.cm.machines.notowner",
                Collections.<String>emptyList());
            return;
        }

        if (action == MessageMachineAccessAction.TOGGLE_LOCK) {
            data.setLocked(roomId, !data.isLocked(roomId));
        } else if (action == MessageMachineAccessAction.ADD || action == MessageMachineAccessAction.REMOVE) {
            String playerName = name == null ? "" : name.trim();
            if (playerName.isEmpty()) {
                sendResponse(
                    player,
                    roomId,
                    data.getRoomOwnerName(roomId),
                    data.isLocked(roomId),
                    true,
                    "command.cm.machines.nameempty",
                    Collections.<String>emptyList());
                return;
            }

            EntityPlayerMP target = MinecraftServer.getServer()
                .getConfigurationManager()
                .func_152612_a(playerName);
            UUID targetId = target == null ? findAllowlistId(data, roomId, playerName) : target.getUniqueID();
            if (targetId == null) {
                sendResponse(
                    player,
                    roomId,
                    data.getRoomOwnerName(roomId),
                    data.isLocked(roomId),
                    true,
                    "gui.cm:machine.access.playernotfound",
                    Collections.<String>emptyList());
                return;
            }

            if (action == MessageMachineAccessAction.ADD) {
                data.addAllowlist(roomId, targetId, target == null ? playerName : target.getCommandSenderName());
            } else {
                data.removeAllowlist(roomId, targetId);
            }
        }

        send(player, roomId);
    }

    private static boolean canManage(MachineSaveData data, EntityPlayerMP player, int roomId) {
        if (PlayerUtils.isPlayerOpped(player)) {
            return true;
        }
        UUID owner = data.getRoomOwner(roomId);
        return owner != null && owner.equals(player.getUniqueID());
    }

    private static UUID findAllowlistId(MachineSaveData data, int roomId, String name) {
        for (Map.Entry<UUID, String> entry : data.getAllowlist(roomId)
            .entrySet()) {
            if (name.equalsIgnoreCase(entry.getValue())) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static void sendResponse(EntityPlayerMP player, int roomId, String ownerName, boolean locked,
        boolean canManage, String error, List<String> allowlist) {
        PacketHandler.INSTANCE
            .sendTo(new MessageMachineAccessResponse(roomId, ownerName, locked, canManage, error, allowlist), player);
    }
}
