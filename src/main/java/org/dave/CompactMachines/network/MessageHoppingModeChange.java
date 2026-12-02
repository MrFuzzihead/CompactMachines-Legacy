package org.dave.CompactMachines.network;

import net.minecraft.entity.player.EntityPlayerMP;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.ServerThreadExecutor;
import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.utility.PlayerUtils;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageHoppingModeChange implements IMessage, IMessageHandler<MessageHoppingModeChange, IMessage> {

    private static final int MIN_HOPPING_MODE = 0;
    private static final int MAX_HOPPING_MODE = 4;

    int coord, side, hoppingMode;

    public MessageHoppingModeChange() {}

    public MessageHoppingModeChange(int coord, int side, int hoppingMode) {
        this.coord = coord;
        this.side = side;
        this.hoppingMode = hoppingMode;
    }

    @Override
    public IMessage onMessage(final MessageHoppingModeChange message, MessageContext ctx) {
        final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
        if (player == null) {
            return null;
        }

        // Validate on the Netty thread before scheduling anything, so a malformed packet cannot create a server-thread
        // task or a storage entry for arbitrary coordinates.
        if (message.coord < 0 || message.side < 0
            || message.side > 5
            || message.hoppingMode < MIN_HOPPING_MODE
            || message.hoppingMode > MAX_HOPPING_MODE) {
            return null;
        }

        ServerThreadExecutor.execute(new Runnable() {

            @Override
            public void run() {
                applyChange(player, message.coord, message.side, message.hoppingMode);
            }
        });

        return null;
    }

    private static void applyChange(EntityPlayerMP player, int coord, int side, int hoppingMode) {
        MachineSaveData machineData = CompactMachines.instance.machineHandler;
        if (machineData == null || !machineData.hasRoomSize(coord)) {
            return;
        }

        // The hopping button only exists on the interface GUI inside a machine room. Require the sender to still be
        // in the machine dimension and in that room; this prevents changing hopper direction for another player's
        // room with a crafted packet.
        if (player.dimension != ConfigurationHandler.dimensionId || PlayerUtils.getPlayerCoords(player) != coord) {
            return;
        }

        SharedStorageHandler storageHandler = SharedStorageHandler.instance(false);
        if (storageHandler == null) {
            return;
        }

        storageHandler.setHoppingModeForAll(coord, side, hoppingMode);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        coord = buf.readInt();
        side = buf.readInt();
        hoppingMode = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(coord);
        buf.writeInt(side);
        buf.writeInt(hoppingMode);
    }

}
