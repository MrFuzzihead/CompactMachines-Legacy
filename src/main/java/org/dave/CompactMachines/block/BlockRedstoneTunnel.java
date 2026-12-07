package org.dave.CompactMachines.block;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.tileentity.TileEntityRedstoneTunnel;

/**
 * Legacy redstone-tunnel block alias. New tunnels are the universal {@link BlockTunnel}; this remains registered only
 * so existing worlds load and behave as universal tunnels.
 */
@Deprecated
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
}
