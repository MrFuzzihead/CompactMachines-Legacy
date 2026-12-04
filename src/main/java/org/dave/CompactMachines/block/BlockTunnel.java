package org.dave.CompactMachines.block;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

public class BlockTunnel extends BlockInterface {

    public BlockTunnel() {
        super();
        this.setBlockName(Names.Blocks.TUNNEL);
        this.setBlockTextureName(Names.Blocks.TUNNEL);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityTunnel();
    }
}
