package org.dave.CompactMachines.block;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.dave.CompactMachines.machines.tools.RedstoneTunnelTools;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.tileentity.TileEntityRedstoneTunnel;

public class BlockRedstoneTunnel extends BlockTunnel {

    public BlockRedstoneTunnel() {
        super();
        this.setBlockName(Names.Blocks.REDSTONE_TUNNEL);
        this.setBlockTextureName(Names.Blocks.REDSTONE_TUNNEL);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityRedstoneTunnel();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        if (player != null && player.isSneaking()) {
            return false;
        }

        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityRedstoneTunnel)) {
            return false;
        }

        TileEntityRedstoneTunnel tunnel = (TileEntityRedstoneTunnel) tile;
        tunnel.toggleOutput();
        if (player != null) {
            int signal = tunnel.isOutput() ? tunnel.getInsideSignal(x, y, z) : tunnel.getSignal();
            player.addChatMessage(
                new ChatComponentText(
                    "Redstone Tunnel: " + (tunnel.isOutput() ? "Output" : "Input")
                        + " ("
                        + net.minecraftforge.common.util.ForgeDirection.getOrientation(tunnel.side)
                        + "), signal "
                        + signal));
            if (signal == 0) {
                StringBuilder adjacent = new StringBuilder("Adjacent:");
                for (net.minecraftforge.common.util.ForgeDirection direction : net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS) {
                    int bx = x + direction.offsetX;
                    int by = y + direction.offsetY;
                    int bz = z + direction.offsetZ;
                    Block block = world.getBlock(bx, by, bz);
                    int power = Math.max(
                        world.getIndirectPowerLevelTo(
                            bx,
                            by,
                            bz,
                            direction.getOpposite()
                                .ordinal()),
                        world.isBlockProvidingPowerTo(
                            bx,
                            by,
                            bz,
                            direction.getOpposite()
                                .ordinal()));
                    int anyPower = 0;
                    for (net.minecraftforge.common.util.ForgeDirection test : net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS) {
                        anyPower = Math.max(
                            anyPower,
                            Math.max(
                                world.getIndirectPowerLevelTo(bx, by, bz, test.ordinal()),
                                world.isBlockProvidingPowerTo(bx, by, bz, test.ordinal())));
                    }
                    adjacent.append(' ')
                        .append(direction)
                        .append('=')
                        .append(Block.blockRegistry.getNameForObject(block))
                        .append("[meta=")
                        .append(world.getBlockMetadata(bx, by, bz))
                        .append(", p=")
                        .append(power)
                        .append(", any=")
                        .append(anyPower)
                        .append(']');
                }
                player.addChatMessage(new ChatComponentText(adjacent.toString()));
            }
        }
        world.markBlockForUpdate(x, y, z);
        world.notifyBlocksOfNeighborChange(x, y, z, this);
        RedstoneTunnelTools.notifyMachineNeighbors(tunnel.coords);
        return true;
    }

    @Override
    public boolean canProvidePower() {
        return true;
    }

    @Override
    public int isProvidingWeakPower(IBlockAccess world, int x, int y, int z, int side) {
        if (!(world instanceof World) || ((World) world).isRemote) {
            return 0;
        }

        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityRedstoneTunnel ? ((TileEntityRedstoneTunnel) tile).getSignal() : 0;
    }

    @Override
    public int isProvidingStrongPower(IBlockAccess world, int x, int y, int z, int side) {
        return 0;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, net.minecraft.block.Block block) {
        if (world.isRemote) {
            return;
        }

        notifyMachineIfOutputChanged(world, x, y, z);
    }

    @Override
    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        if (!(world instanceof World) || ((World) world).isRemote) {
            return;
        }

        notifyMachineIfOutputChanged(world, x, y, z);
    }

    private void notifyMachineIfOutputChanged(IBlockAccess world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityRedstoneTunnel && ((TileEntityRedstoneTunnel) tile).isOutput()) {
            TileEntityRedstoneTunnel tunnel = (TileEntityRedstoneTunnel) tile;
            if (tunnel.updateOutputSignal(tunnel.getInsideSignal(x, y, z))) {
                RedstoneTunnelTools.notifyMachineNeighbors(tunnel.coords);
            }
        }
    }
}
