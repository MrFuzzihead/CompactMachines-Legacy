package org.dave.CompactMachines.block;

import net.minecraft.block.ITileEntityProvider;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.creativetab.CreativeTabCM;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.machines.tools.RedstoneTunnelTools;
import org.dave.CompactMachines.machines.tools.TunnelTools;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockTunnel extends BlockProtected implements ITileEntityProvider {

    private final IIcon[] sideIcons = new IIcon[6];

    public BlockTunnel() {
        super();
        this.setBlockName(Names.Blocks.TUNNEL);
        this.setBlockTextureName(Names.Blocks.TUNNEL);
        this.setLightOpacity(1);
        this.setCreativeTab(CreativeTabCM.CM_TAB);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        blockIcon = register.registerIcon("compactmachines:tunnel");
        String[] names = { "down", "up", "north", "south", "west", "east" };
        for (int i = 0; i < names.length; i++) {
            sideIcons[i] = register.registerIcon("compactmachines:tunnel_" + names[i]);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        IIcon directional = directionalIcon(metadata - 1);
        return directional == null ? blockIcon : directional;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        IIcon directional = directionalIcon(world.getBlockMetadata(x, y, z) - 1);
        if (directional != null) {
            return directional;
        }

        // Tunnels placed before metadata stored the side keep the side in the tile entity.
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityTunnel) {
            directional = directionalIcon(((TileEntityTunnel) tile).side);
            if (directional != null) {
                return directional;
            }
        }
        return blockIcon;
    }

    @SideOnly(Side.CLIENT)
    private IIcon directionalIcon(int machineSide) {
        return machineSide >= 0 && machineSide < sideIcons.length ? sideIcons[machineSide] : null;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityTunnel();
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return CubeTools.shouldSideBeRendered(world, x, y, z, side);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
        if (world.isRemote || player == null || !player.isSneaking() || player.getCurrentEquippedItem() != null) {
            return;
        }
        TunnelTools.removeTunnel(world, x, y, z, player);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int faceHit, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote || player == null) {
            return false;
        }
        if (player.isSneaking()) {
            if (player.getCurrentEquippedItem() == null) {
                return TunnelTools.removeTunnel(world, x, y, z, player);
            }
            return false;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityTunnel)) {
            return false;
        }
        TileEntityTunnel tunnel = (TileEntityTunnel) tile;
        tunnel.toggleRedstoneOutput();
        player.addChatMessage(
            new ChatComponentText(
                "Tunnel redstone: " + (tunnel.isRedstoneOutput() ? "Output" : "Input")
                    + " ("
                    + ForgeDirection.getOrientation(tunnel.side)
                    + ")"));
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
        return tile instanceof TileEntityTunnel ? ((TileEntityTunnel) tile).getSignal() : 0;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, net.minecraft.block.Block block) {
        if (!world.isRemote) {
            markComputerCraftBridgeDirty(world, x, y, z);
            updateRedstoneOutput(world, x, y, z);
        }
    }

    @Override
    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        if (world instanceof World && !((World) world).isRemote) {
            markComputerCraftBridgeDirty((World) world, x, y, z);
            updateRedstoneOutput((World) world, x, y, z);
        }
    }

    private void markComputerCraftBridgeDirty(World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityTunnel) {
            ((TileEntityTunnel) tile).markComputerCraftBridgeDirty();
        }
    }

    private void updateRedstoneOutput(World world, int x, int y, int z) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityTunnel) || !((TileEntityTunnel) tile).isRedstoneOutput()) {
            return;
        }
        TileEntityTunnel tunnel = (TileEntityTunnel) tile;
        if (tunnel.updateOutputSignal(tunnel.getInsideSignal(x, y, z))) {
            RedstoneTunnelTools.notifyMachineNeighbors(tunnel.coords);
        }
    }
}
