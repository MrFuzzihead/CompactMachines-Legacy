package org.dave.CompactMachines.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.block.BlockTunnel;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityInterface;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

public class ItemTunnelTool extends ItemCM {

    public ItemTunnelTool() {
        super();
        this.setUnlocalizedName(Names.Items.TUNNELTOOL);
        this.setMaxStackSize(1);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int face,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }

        MachineSaveData data = CompactMachines.instance.machineHandler;
        if (data == null
            || world.provider.dimensionId != org.dave.CompactMachines.handler.ConfigurationHandler.dimensionId) {
            return false;
        }

        int roomId = -1;
        int side = -1;
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityInterface) {
            TileEntityInterface iface = (TileEntityInterface) tile;
            roomId = iface.coords;
            side = iface.side;
        } else
            if (world.getBlock(x, y, z) == ModBlocks.innerwall || world.getBlock(x, y, z) == ModBlocks.innerwalldecor) {
                roomId = data.getRoomIdAt(x, y, z);
                side = sideForWall(data, roomId, x, y, z);
            }

        if (roomId < 0 || side < 0 || !data.hasRoomSize(roomId)) {
            return false;
        }

        if (world.getBlock(x, y, z) instanceof BlockTunnel) {
            if (player == null || !player.isSneaking()) {
                return false;
            }
            return removeTunnel(world, x, y, z, data, roomId, side);
        }

        Block previousBlock = world.getBlock(x, y, z);
        int previousMeta = world.getBlockMetadata(x, y, z);
        world.setBlock(x, y, z, ModBlocks.tunnel, 0, 3);
        TileEntity placed = world.getTileEntity(x, y, z);
        if (!(placed instanceof TileEntityTunnel)) {
            return false;
        }

        TileEntityTunnel tunnel = (TileEntityTunnel) placed;
        tunnel.setCoordSide(roomId, side);
        tunnel.setOriginalBlock(previousBlock, previousMeta);
        tunnel.markDirty();
        world.markBlockForUpdate(x, y, z);
        // The setBlock call above notifies neighbors before the new tunnel knows its room/side. Notify again now
        // that it can report a valid energy/fluid/item connection, so adjacent pipes rescan this block.
        world.notifyBlocksOfNeighborChange(x, y, z, ModBlocks.tunnel);
        return true;
    }

    private static boolean removeTunnel(World world, int x, int y, int z, MachineSaveData data, int roomId, int side) {
        TileEntity tile = world.getTileEntity(x, y, z);
        Block restore = null;
        int restoreMeta = 0;

        if (tile instanceof TileEntityTunnel) {
            TileEntityTunnel tunnel = (TileEntityTunnel) tile;
            Block original = tunnel.getOriginalBlock();
            if (original != null && !(original instanceof BlockTunnel)) {
                restore = original;
                restoreMeta = tunnel.getOriginalBlockMeta();
            }
        }

        if (restore == null) {
            restore = isPresetInterface(data, roomId, side, x, y, z) ? ModBlocks.interfaceblock : ModBlocks.innerwall;
        }

        world.setBlock(x, y, z, restore, restoreMeta, 3);
        TileEntity placed = world.getTileEntity(x, y, z);
        if (placed instanceof TileEntityInterface) {
            ((TileEntityInterface) placed).setCoordSide(roomId, side);
            placed.markDirty();
        }

        world.markBlockForUpdate(x, y, z);
        world.notifyBlocksOfNeighborChange(x, y, z, restore);
        return true;
    }

    private static boolean isPresetInterface(MachineSaveData data, int roomId, int side, int x, int y, int z) {
        Vec3 position = CubeTools
            .getInterfacePosition(roomId, data.getRoomSize(roomId), ForgeDirection.getOrientation(side));
        return (int) Math.floor(position.xCoord) == x && (int) Math.floor(position.yCoord) == y
            && (int) Math.floor(position.zCoord) == z;
    }

    private static int sideForWall(MachineSaveData data, int roomId, int x, int y, int z) {
        ChunkCoordinates origin = data.getRoomOrigin(roomId);
        int size = Reference.getBoxSize(data.getRoomSize(roomId));
        if (x == origin.posX) {
            return ForgeDirection.WEST.ordinal();
        }
        if (x == origin.posX + size) {
            return ForgeDirection.EAST.ordinal();
        }
        if (z == origin.posZ) {
            return ForgeDirection.NORTH.ordinal();
        }
        if (z == origin.posZ + size) {
            return ForgeDirection.SOUTH.ordinal();
        }
        if (y == origin.posY) {
            return ForgeDirection.DOWN.ordinal();
        }
        if (y == origin.posY + size) {
            return ForgeDirection.UP.ordinal();
        }
        return -1;
    }
}
