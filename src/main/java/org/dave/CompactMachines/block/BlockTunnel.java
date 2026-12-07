package org.dave.CompactMachines.block;

import net.minecraft.block.ITileEntityProvider;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

public class BlockTunnel extends BlockProtected implements ITileEntityProvider {

    public BlockTunnel() {
        super();
        this.setBlockName(Names.Blocks.TUNNEL);
        this.setBlockTextureName(Names.Blocks.TUNNEL);
        this.setLightOpacity(1);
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
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int faceHit, float hitX,
        float hitY, float hitZ) {
        return false;
    }
}
