package org.dave.CompactMachines.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.block.BlockTunnel;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.machines.MachineSaveData;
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
            return false;
        }

        world.setBlock(x, y, z, ModBlocks.tunnel, 0, 3);
        TileEntity placed = world.getTileEntity(x, y, z);
        if (!(placed instanceof TileEntityTunnel)) {
            return false;
        }

        ((TileEntityTunnel) placed).setCoordSide(roomId, side);
        placed.markDirty();
        world.markBlockForUpdate(x, y, z);
        // The setBlock call above notifies neighbors before the new tunnel knows its room/side. Notify again now
        // that it can report a valid energy/fluid/item connection, so adjacent pipes rescan this block.
        world.notifyBlocksOfNeighborChange(x, y, z, ModBlocks.tunnel);
        return true;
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
