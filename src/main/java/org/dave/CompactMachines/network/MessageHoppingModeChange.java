package org.dave.CompactMachines.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.ServerThreadExecutor;
import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.tileentity.TileEntityInterface;
import org.dave.CompactMachines.utility.PlayerUtils;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageHoppingModeChange implements IMessage, IMessageHandler<MessageHoppingModeChange, IMessage> {

    private static final int MIN_HOPPING_MODE = 0;
    private static final int MAX_HOPPING_MODE = 4;

    private int x, y, z, coord, side, hoppingMode;

    public MessageHoppingModeChange() {}

    public MessageHoppingModeChange(int x, int y, int z, int coord, int side, int hoppingMode) {
        this.x = x;
        this.y = y;
        this.z = z;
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

        if (message.hoppingMode < MIN_HOPPING_MODE || message.hoppingMode > MAX_HOPPING_MODE) {
            return null;
        }

        ServerThreadExecutor.execute(new Runnable() {

            @Override
            public void run() {
                applyChange(player, message.x, message.y, message.z, message.coord, message.side, message.hoppingMode);
            }
        });

        return null;
    }

    public static void applyChange(EntityPlayerMP player, int x, int y, int z, int coord, int side, int hoppingMode) {
        if (player.dimension != ConfigurationHandler.dimensionId) {
            return;
        }

        WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(ConfigurationHandler.dimensionId);
        if (world == null) {
            return;
        }

        MachineSaveData machineData = CompactMachines.instance.machineHandler;
        if (machineData == null) {
            return;
        }

        boolean resolvedFromTile = false;
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityInterface) {
            TileEntityInterface iface = (TileEntityInterface) tile;
            coord = iface.coords;
            side = iface.side;
            resolvedFromTile = true;
        }

        if (coord < 0 || side < 0 || side > 5 || !machineData.hasRoomSize(coord)) {
            return;
        }

        // Accept either a valid tile position or the interface's room data. The latter is a fallback for a client
        // whose tile position is stale, and the room check keeps crafted packets from changing another player's room.
        if (!isPlayerNearTile(player, x, y, z, resolvedFromTile) && !isPlayerInRoom(player, coord, machineData)) {
            return;
        }

        SharedStorageHandler storageHandler = SharedStorageHandler.instance(false);
        if (storageHandler == null) {
            return;
        }

        storageHandler.setHoppingModeForAll(coord, side, hoppingMode);
    }

    private static boolean isPlayerNearTile(EntityPlayerMP player, int x, int y, int z, boolean resolvedFromTile) {
        return resolvedFromTile && player.getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D) <= 64.0D;
    }

    private static boolean isPlayerInRoom(EntityPlayerMP player, int coord, MachineSaveData machineData) {
        if (PlayerUtils.getPlayerCoords(player) == coord) {
            return true;
        }

        AxisAlignedBB room = CubeTools.getBoundingBoxForCube(coord, machineData.getRoomSize(coord));
        return room.isVecInside(Vec3.createVectorHelper(player.posX, player.posY, player.posZ));
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        coord = buf.readInt();
        side = buf.readInt();
        hoppingMode = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeInt(coord);
        buf.writeInt(side);
        buf.writeInt(hoppingMode);
    }

}
