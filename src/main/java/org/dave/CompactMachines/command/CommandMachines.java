package org.dave.CompactMachines.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.machines.tools.TeleportTools;
import org.dave.CompactMachines.network.MessageOpenMachineAccess;
import org.dave.CompactMachines.network.PacketHandler;
import org.dave.CompactMachines.utility.PlayerUtils;

public class CommandMachines extends CommandBase {

    @Override
    public String getCommandName() {
        return "compactmachines";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "command.cm.machines.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        EntityPlayerMP player = sender instanceof EntityPlayerMP ? (EntityPlayerMP) sender : null;
        if (player == null) {
            throw new WrongUsageException("command.cm.machines.playeronly");
        }

        MachineSaveData data = CompactMachines.instance.machineHandler;
        if (data == null) {
            throw new WrongUsageException("command.cm.machines.unavailable");
        }

        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            player.addChatMessage(new ChatComponentTranslation("command.cm.machines.usage"));
            return;
        }

        String subcommand = args[0].toLowerCase();
        if ("list".equals(subcommand)) {
            listRooms(player, data);
        } else if ("info".equals(subcommand)) {
            int roomId = requireRoom(player, data, args, 1);
            showInfo(player, data, roomId);
        } else if ("tp".equals(subcommand)) {
            int roomId = requireRoom(player, data, args, 1);
            if (!data.canAccess(roomId, player)) {
                throw new WrongUsageException("command.cm.machines.noaccess");
            }
            TeleportTools.teleportPlayerToCoords(player, roomId, false, true);
        } else if ("lock".equals(subcommand)) {
            int roomId = requireRoom(player, data, args, 1);
            requireOwner(player, data, roomId);
            boolean locked = args.length < 3 ? !data.isLocked(roomId) : parseBoolean(args[2]);
            data.setLocked(roomId, locked);
            player.addChatMessage(
                new ChatComponentTranslation(
                    locked ? "command.cm.machines.locked" : "command.cm.machines.unlocked",
                    roomId));
        } else if ("view".equals(subcommand)) {
            int roomId = requireRoom(player, data, args, 1);
            if (!data.canAccess(roomId, player) && !PlayerUtils.isPlayerOpped(player)) {
                throw new WrongUsageException("command.cm.machines.noaccess");
            }
            PacketHandler.INSTANCE.sendTo(new MessageOpenMachineAccess(roomId), player);
        } else if ("give".equals(subcommand)) {
            int roomId = requireRoom(player, data, args, 1);
            if (!PlayerUtils.isPlayerOpped(player)) {
                throw new WrongUsageException("command.cm.machines.notowner");
            }
            ItemStack stack = new ItemStack(ModBlocks.machine, 1, data.getRoomSize(roomId));
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("coords", roomId);
            tag.setInteger("size", data.getRoomSize(roomId));
            stack.setTagCompound(tag);
            if (!player.inventory.addItemStackToInventory(stack)) {
                player.entityDropItem(stack, 0.5F);
            }
            player.addChatMessage(new ChatComponentTranslation("command.cm.machines.give", roomId));
        } else if ("allowlist".equals(subcommand) || "whitelist".equals(subcommand)) {
            changeAllowlist(player, data, args);
        } else {
            throw new WrongUsageException("command.cm.machines.usage");
        }
    }

    private static void listRooms(EntityPlayerMP player, MachineSaveData data) {
        List<Integer> roomIds = new ArrayList<Integer>(data.getRoomIds());
        Collections.sort(roomIds);
        boolean op = PlayerUtils.isPlayerOpped(player);

        player.addChatMessage(new ChatComponentTranslation("command.cm.machines.list.header", roomIds.size()));
        for (int roomId : roomIds) {
            if (!op && !data.canAccess(roomId, player)) {
                continue;
            }
            player.addChatMessage(
                new ChatComponentTranslation(
                    "command.cm.machines.list.entry",
                    roomId,
                    data.getRoomSize(roomId),
                    ownerName(data, roomId),
                    data.isLocked(roomId) ? "locked" : "open"));
        }
    }

    private static void showInfo(EntityPlayerMP player, MachineSaveData data, int roomId) {
        if (!data.canAccess(roomId, player) && !PlayerUtils.isPlayerOpped(player)) {
            throw new WrongUsageException("command.cm.machines.noaccess");
        }

        player.addChatMessage(
            new ChatComponentTranslation(
                "command.cm.machines.info",
                roomId,
                data.getRoomSize(roomId),
                data.getRoomOrigin(roomId).posX,
                data.getRoomOrigin(roomId).posY,
                data.getRoomOrigin(roomId).posZ,
                ownerName(data, roomId),
                data.isLocked(roomId) ? "locked" : "open"));
        for (Map.Entry<UUID, String> entry : data.getAllowlist(roomId)
            .entrySet()) {
            player
                .addChatMessage(new ChatComponentTranslation("command.cm.machines.allowlist.entry", entry.getValue()));
        }
    }

    private static void changeAllowlist(EntityPlayerMP player, MachineSaveData data, String[] args) {
        int roomId = requireRoom(player, data, args, 1);
        requireOwner(player, data, roomId);

        if (args.length < 4 || !("add".equalsIgnoreCase(args[1]) || "remove".equalsIgnoreCase(args[1]))) {
            throw new WrongUsageException("command.cm.machines.allowlist.usage");
        }

        EntityPlayerMP target = MinecraftServer.getServer()
            .getConfigurationManager()
            .func_152612_a(args[3]);
        if (target == null) {
            throw new WrongUsageException("command.cm.machines.playernotfound", args[3]);
        }

        if ("add".equalsIgnoreCase(args[1])) {
            data.addAllowlist(roomId, target.getUniqueID(), target.getCommandSenderName());
            player.addChatMessage(
                new ChatComponentTranslation(
                    "command.cm.machines.allowlist.added",
                    target.getCommandSenderName(),
                    roomId));
        } else {
            data.removeAllowlist(roomId, target.getUniqueID());
            player.addChatMessage(
                new ChatComponentTranslation(
                    "command.cm.machines.allowlist.removed",
                    target.getCommandSenderName(),
                    roomId));
        }
    }

    private static int requireRoom(EntityPlayerMP player, MachineSaveData data, String[] args, int index) {
        if (args.length <= index) {
            throw new WrongUsageException("command.cm.machines.usage");
        }

        int roomId;
        try {
            roomId = Integer.parseInt(args[index]);
        } catch (NumberFormatException e) {
            throw new WrongUsageException("command.cm.machines.invalidroom", args[index]);
        }
        if (!data.hasRoomSize(roomId)) {
            throw new WrongUsageException("command.cm.machines.noroom", roomId);
        }
        return roomId;
    }

    private static void requireOwner(EntityPlayerMP player, MachineSaveData data, int roomId) {
        if (PlayerUtils.isPlayerOpped(player)) {
            return;
        }
        UUID owner = data.getRoomOwner(roomId);
        if (owner == null || !owner.equals(player.getUniqueID())) {
            throw new WrongUsageException("command.cm.machines.notowner");
        }
    }

    private static boolean parseBoolean(String value) {
        if ("true".equalsIgnoreCase(value) || "on".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value) || "off".equalsIgnoreCase(value)) {
            return false;
        }
        throw new WrongUsageException("command.cm.machines.invalidboolean", value);
    }

    private static String ownerName(MachineSaveData data, int roomId) {
        String owner = data.getRoomOwnerName(roomId);
        return owner == null || owner.isEmpty() ? "-" : owner;
    }
}
