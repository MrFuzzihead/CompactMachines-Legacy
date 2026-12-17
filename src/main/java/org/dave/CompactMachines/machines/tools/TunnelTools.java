package org.dave.CompactMachines.machines.tools;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.block.BlockTunnel;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.init.ModItems;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

/** Shared placement and removal rules for the tunnel item. */
public final class TunnelTools {

    private TunnelTools() {}

    public static boolean placeTunnel(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        if (world.isRemote) {
            return true;
        }

        MachineSaveData data = CompactMachines.instance.machineHandler;
        if (data == null || world.provider.dimensionId != ConfigurationHandler.dimensionId) {
            return false;
        }

        Block currentBlock = world.getBlock(x, y, z);
        if (currentBlock == ModBlocks.tunnel) {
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

        ChunkCoordinates existing = data.getTunnel(roomId, side);
        if (existing != null) {
            TileEntity existingTile = world.getTileEntity(existing.posX, existing.posY, existing.posZ);
            if (existingTile instanceof TileEntityTunnel) {
                return false;
            }
            data.removeTunnel(roomId, side);
        }

        Block previousBlock = currentBlock;
        int previousMeta = world.getBlockMetadata(x, y, z);
        // Encode the side in metadata so the directional texture is available on the placement update.
        if (!world.setBlock(x, y, z, ModBlocks.tunnel, side + 1, 3)) {
            return false;
        }

        TileEntity placed = world.getTileEntity(x, y, z);
        if (!(placed instanceof TileEntityTunnel)) {
            world.setBlock(x, y, z, previousBlock, previousMeta, 3);
            return false;
        }

        TileEntityTunnel tunnel = (TileEntityTunnel) placed;
        tunnel.setCoordSide(roomId, side);
        tunnel.setOriginalBlock(previousBlock, previousMeta);
        data.setTunnel(roomId, side, x, y, z);
        tunnel.markComputerCraftBridgeDirty();
        tunnel.markDirty();
        world.markBlockForUpdate(x, y, z);
        world.markBlockRangeForRenderUpdate(x, y, z, x, y, z);
        // setBlock notified neighbours before the tunnel had its room/side. Notify again so pipes rescan.
        world.notifyBlocksOfNeighborChange(x, y, z, ModBlocks.tunnel);

        if (stack != null && (player == null || !player.capabilities.isCreativeMode)) {
            stack.stackSize--;
        }
        return true;
    }

    public static boolean removeTunnel(World world, int x, int y, int z, EntityPlayer player) {
        if (world.isRemote) {
            return false;
        }

        MachineSaveData data = CompactMachines.instance.machineHandler;
        if (data == null) {
            return false;
        }

        TileEntity tile = world.getTileEntity(x, y, z);
        Block restore = null;
        int restoreMeta = 0;
        int roomId = -1;
        int side = -1;

        if (tile instanceof TileEntityTunnel) {
            TileEntityTunnel tunnel = (TileEntityTunnel) tile;
            roomId = tunnel.coords;
            side = tunnel.side;
            tunnel.detachComputerCraftBridge();

            Block original = tunnel.getOriginalBlock();
            if (original != null && !(original instanceof BlockTunnel)) {
                restore = original;
                restoreMeta = tunnel.getOriginalBlockMeta();
            }
        }

        if (restore == null) {
            if (roomId < 0 || side < 0 || !data.hasRoomSize(roomId)) {
                roomId = data.getRoomIdAt(x, y, z);
                side = sideForWall(data, roomId, x, y, z);
            }
            restore = ModBlocks.innerwall;
        }

        if (roomId >= 0 && side >= 0) {
            ChunkCoordinates mapped = data.getTunnel(roomId, side);
            if (mapped != null && mapped.posX == x && mapped.posY == y && mapped.posZ == z) {
                data.removeTunnel(roomId, side);
            }
        }

        world.setBlock(x, y, z, restore, restoreMeta, 3);
        world.markBlockForUpdate(x, y, z);
        world.markBlockRangeForRenderUpdate(x, y, z, x, y, z);
        world.notifyBlocksOfNeighborChange(x, y, z, restore);

        if (player != null) {
            ItemStack tunnel = new ItemStack(ModItems.tunnel);
            if (player.inventory.addItemStackToInventory(tunnel)) {
                player.inventory.markDirty();
                if (player instanceof EntityPlayerMP) {
                    ((EntityPlayerMP) player).inventoryContainer.detectAndSendChanges();
                }
                world.playSoundAtEntity(player, "random.pop", 0.2F, 1.0F);
            } else {
                // Full inventory: drop it at the player, not at the wall, so it cannot fall into the room void.
                player.dropPlayerItemWithRandomChoice(tunnel, false);
            }
        }
        return true;
    }

    private static int sideForWall(MachineSaveData data, int roomId, int x, int y, int z) {
        if (roomId < 0 || !data.hasRoomSize(roomId)) {
            return -1;
        }

        ChunkCoordinates origin = data.getRoomOrigin(roomId);
        int size = Reference.getBoxSize(data.getRoomSize(roomId));
        if (x == origin.posX) {
            return net.minecraftforge.common.util.ForgeDirection.WEST.ordinal();
        }
        if (x == origin.posX + size) {
            return net.minecraftforge.common.util.ForgeDirection.EAST.ordinal();
        }
        if (z == origin.posZ) {
            return net.minecraftforge.common.util.ForgeDirection.NORTH.ordinal();
        }
        if (z == origin.posZ + size) {
            return net.minecraftforge.common.util.ForgeDirection.SOUTH.ordinal();
        }
        if (y == origin.posY) {
            return net.minecraftforge.common.util.ForgeDirection.DOWN.ordinal();
        }
        if (y == origin.posY + size) {
            return net.minecraftforge.common.util.ForgeDirection.UP.ordinal();
        }
        return -1;
    }
}
