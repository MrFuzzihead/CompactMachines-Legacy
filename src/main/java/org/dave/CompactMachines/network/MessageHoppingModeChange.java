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

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageHoppingModeChange implements IMessage, IMessageHandler<MessageHoppingModeChange, IMessage> {

    private static final int MIN_HOPPING_MODE = 0;
    private static final int MAX_HOPPING_MODE = 4;

    private int x, y, z, hoppingMode;

    public MessageHoppingModeChange() {}

    public MessageHoppingModeChange(int x, int y, int z, int hoppingMode) {
        this.x = x;
        this.y = y;
        this.z = z;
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
                applyChange(player, message.x, message.y, message.z, message.hoppingMode);
            }
        });

        return null;
    }

    private static void applyChange(EntityPlayerMP player, int x, int y, int z, int hoppingMode) {
        if (player.dimension != ConfigurationHandler.dimensionId) {
            return;
        }

        WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(ConfigurationHandler.dimensionId);
        if (world == null) {
            return;
        }

        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityInterface)) {
            return;
        }

        TileEntityInterface iface = (TileEntityInterface) tile;
        int coord = iface.coords;
        int side = iface.side;
        MachineSaveData machineData = CompactMachines.instance.machineHandler;
        if (machineData == null || coord < 0 || side < 0 || side > 5 || !machineData.hasRoomSize(coord)) {
            return;
        }

        // The hopping button only exists on the interface/tunnel GUI inside a machine room. Require the sender to
        // still be physically in that room; this prevents changing another player's room with a crafted packet and
        // does not depend on client-side tile synchronization or the player's teleport history.
        if (!isPlayerInRoom(player, coord, machineData)) {
            return;
        }

        SharedStorageHandler storageHandler = SharedStorageHandler.instance(false);
        if (storageHandler == null) {
            return;
        }

        storageHandler.setHoppingModeForAll(coord, side, hoppingMode);
    }

    private static boolean isPlayerInRoom(EntityPlayerMP player, int coord, MachineSaveData machineData) {
        AxisAlignedBB room = CubeTools.getBoundingBoxForCube(coord, machineData.getRoomSize(coord));
        return room.isVecInside(Vec3.createVectorHelper(player.posX, player.posY, player.posZ));
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        hoppingMode = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeInt(hoppingMode);
    }

}
