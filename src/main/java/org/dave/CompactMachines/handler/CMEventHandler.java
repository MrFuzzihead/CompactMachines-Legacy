package org.dave.CompactMachines.handler;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.network.MessageConfiguration;
import org.dave.CompactMachines.network.MessageMachinePositions;
import org.dave.CompactMachines.network.PacketHandler;
import org.dave.CompactMachines.utility.LogHelper;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

public class CMEventHandler {

    @SubscribeEvent
    public void onClientConnect(FMLNetworkEvent.ServerConnectionFromClientEvent event) {
        if (!event.isLocal && event.handler instanceof NetHandlerPlayServer) {
            NetHandlerPlayServer nhps = (NetHandlerPlayServer) event.handler;
            EntityPlayerMP player = nhps.playerEntity;

            LogHelper.info("Sending configuration to client: " + player.getDisplayName());
            event.manager.scheduleOutboundPacket(PacketHandler.INSTANCE.getPacketFrom(new MessageConfiguration()));
        }
    }

    @SubscribeEvent
    public void loadWorld(WorldEvent.Load event) {
        if (!event.world.isRemote && event.world.provider.dimensionId == ConfigurationHandler.dimensionId) {
            LogHelper.info("Loading machine world!");
            MachineSaveData machineHandler = (MachineSaveData) event.world.mapStorage
                .loadData(MachineSaveData.class, "MachineHandler");
            if (machineHandler == null) {
                machineHandler = new MachineSaveData(event.world);
                machineHandler.markDirty();
            }

            machineHandler.setWorld(event.world);

            event.world.mapStorage.setData("MachineHandler", machineHandler);
            CompactMachines.instance.machineHandler = machineHandler;
        }
    }

    @SubscribeEvent
    public void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP) || CompactMachines.instance.machineHandler == null) {
            return;
        }

        MachineSaveData data = CompactMachines.instance.machineHandler;
        PacketHandler.INSTANCE.sendTo(
            new MessageMachinePositions(data.getRoomPositions(), data.getRoomSizes()),
            (EntityPlayerMP) event.player);
    }

    @SubscribeEvent
    public void playerSleepInBed(PlayerSleepInBedEvent event) {
        if (event.entityPlayer == null || event.entityPlayer.worldObj == null
            || event.entityPlayer.worldObj.provider.dimensionId != ConfigurationHandler.dimensionId) {
            return;
        }
        if (!ConfigurationHandler.allowRespawning) {
            event.result = net.minecraft.entity.player.EntityPlayer.EnumStatus.NOT_POSSIBLE_HERE;
            event.entityPlayer
                .addChatMessage(new net.minecraft.util.ChatComponentTranslation("hint.cm.cant_sleep_here"));
            return;
        }
        if (CompactMachines.instance.machineHandler != null) {
            CompactMachines.instance.machineHandler.setBedLocation(event.entityPlayer);
        }
    }

    @SubscribeEvent
    public void playerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.toDim != ConfigurationHandler.dimensionId) {
            return;
        }

        if (event.player == null) {
            return;
        }

        if (ConfigurationHandler.allowEnterWithoutPSD) {
            return;
        }

        NBTTagCompound playerNBT = event.player.getEntityData();
        if (!playerNBT.getBoolean("isUsingPSD")) {
            event.player.addPotionEffect(new PotionEffect(Potion.wither.id, 300, 2, false)); // Wither
            event.player.addPotionEffect(new PotionEffect(Potion.confusion.id, 300, 5, false)); // Nausea
        } else {
            playerNBT.removeTag("isUsingPSD");
        }
    }

}
