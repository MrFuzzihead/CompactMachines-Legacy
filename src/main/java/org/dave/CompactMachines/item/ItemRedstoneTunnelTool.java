package org.dave.CompactMachines.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.block.BlockRedstoneTunnel;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.machines.tools.RedstoneTunnelTools;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityInterface;
import org.dave.CompactMachines.tileentity.TileEntityRedstoneTunnel;

public class ItemRedstoneTunnelTool extends ItemCM {

    public ItemRedstoneTunnelTool() {
        super();
        this.setUnlocalizedName(Names.Items.REDSTONETUNNELTOOL);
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

        Block currentBlock = world.getBlock(x, y, z);
        if (currentBlock instanceof BlockRedstoneTunnel) {
            if (player == null || !player.isSneaking()) {
                return false;
            }
            return removeRedstoneTunnel(world, x, y, z, data);
        }

        if (world.getTileEntity(x, y, z) instanceof TileEntityInterface) {
            return false;
        }

        if (currentBlock != ModBlocks.innerwall && currentBlock != ModBlocks.innerwalldecor) {
            return false;
        }

        int roomId = data.getRoomIdAt(x, y, z);
        int side = sideForWall(data, roomId, x, y, z);
        if (roomId < 0 || side < 0 || !data.hasRoomSize(roomId)) {
            return false;
        }

        ChunkCoordinates existing = data.getRedstoneTunnel(roomId, side);
        if (existing != null) {
            TileEntity existingTile = world.getTileEntity(existing.posX, existing.posY, existing.posZ);
            if (existingTile instanceof TileEntityRedstoneTunnel) {
                return false;
            }
            data.removeRedstoneTunnel(roomId, side);
        }

        Block previousBlock = currentBlock;
        int previousMeta = world.getBlockMetadata(x, y, z);
        world.setBlock(x, y, z, ModBlocks.redstonetunnel, 0, 3);
        TileEntity placed = world.getTileEntity(x, y, z);
        if (!(placed instanceof TileEntityRedstoneTunnel)) {
            return false;
        }

        TileEntityRedstoneTunnel tunnel = (TileEntityRedstoneTunnel) placed;
        tunnel.setCoordSide(roomId, side);
        tunnel.setOriginalBlock(previousBlock, previousMeta);
        tunnel.markDirty();
        data.setRedstoneTunnel(roomId, side, x, y, z);
        world.markBlockForUpdate(x, y, z);
        world.notifyBlocksOfNeighborChange(x, y, z, ModBlocks.redstonetunnel);
        RedstoneTunnelTools.notifyMachineNeighbors(roomId);
        return true;
    }

    private static boolean removeRedstoneTunnel(World world, int x, int y, int z, MachineSaveData data) {
        TileEntity tile = world.getTileEntity(x, y, z);
        Block restore = ModBlocks.innerwall;
        int restoreMeta = 0;
        int roomId = -1;
        int side = -1;

        if (tile instanceof TileEntityRedstoneTunnel) {
            TileEntityRedstoneTunnel tunnel = (TileEntityRedstoneTunnel) tile;
            roomId = tunnel.coords;
            side = tunnel.side;
            Block original = tunnel.getOriginalBlock();
            if (original != null && !(original instanceof BlockRedstoneTunnel)) {
                restore = original;
                restoreMeta = tunnel.getOriginalBlockMeta();
            }
        }

        if (roomId < 0 || side < 0) {
            roomId = data.getRoomIdAt(x, y, z);
            side = sideForWall(data, roomId, x, y, z);
        }

        if (roomId >= 0 && side >= 0) {
            ChunkCoordinates mapped = data.getRedstoneTunnel(roomId, side);
            if (mapped != null && mapped.posX == x && mapped.posY == y && mapped.posZ == z) {
                data.removeRedstoneTunnel(roomId, side);
            }
        }

        world.setBlock(x, y, z, restore, restoreMeta, 3);
        world.markBlockForUpdate(x, y, z);
        world.notifyBlocksOfNeighborChange(x, y, z, restore);
        if (roomId >= 0) {
            RedstoneTunnelTools.notifyMachineNeighbors(roomId);
        }
        return true;
    }

    private static int sideForWall(MachineSaveData data, int roomId, int x, int y, int z) {
        if (roomId < 0) {
            return -1;
        }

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
