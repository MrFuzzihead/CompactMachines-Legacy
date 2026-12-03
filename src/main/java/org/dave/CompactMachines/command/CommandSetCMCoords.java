package org.dave.CompactMachines.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.item.ItemBlockMachine;
import org.dave.CompactMachines.machines.MachineSaveData;

public class CommandSetCMCoords extends CommandBase {

    @Override
    public String getCommandName() {
        return "setCMCoords";
    }

    @Override
    public String getCommandUsage(ICommandSender commandSender) {
        return "command.cm.setCMCoords.usage";
    }

    @Override
    public void processCommand(ICommandSender commandSender, String[] args) {

        if (args.length < 1) {
            throw new WrongUsageException("command.cm.setCMCoords.usage");
        }

        int coords = -1;
        try {
            coords = Integer.parseInt(args[0]);
        } catch (Exception e) {
            throw new WrongUsageException("command.cm.setCMCoords.usage");
        }

        if (!(commandSender instanceof EntityPlayer)) {
            throw new WrongUsageException("command.cm.setCMCoords.playeronly");
        }

        EntityPlayer player = (EntityPlayer) commandSender;
        MachineSaveData machineData = CompactMachines.instance.machineHandler;
        if (coords < 0 || machineData == null || !machineData.hasRoomSize(coords)) {
            throw new WrongUsageException("command.cm.setCMCoords.noroom");
        }

        ItemStack itemStack = player.getCurrentEquippedItem();
        if (itemStack == null || !(itemStack.getItem() instanceof ItemBlockMachine)) {
            throw new WrongUsageException("command.cm.setCMCoords.noblock");
        }

        if (!itemStack.hasTagCompound()) {
            itemStack.setTagCompound(new NBTTagCompound());
        }

        itemStack.stackTagCompound.setInteger("coords", coords);
        player.addChatMessage(new ChatComponentTranslation("command.cm.setCMCoords.success"));
    }

}
