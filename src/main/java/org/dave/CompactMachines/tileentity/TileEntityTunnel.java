package org.dave.CompactMachines.tileentity;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;

import org.dave.CompactMachines.reference.Names;

/**
 * A configurable wall port. It is intentionally an interface tile subclass so all existing item, fluid, energy, gas
 * and optional-mod interfaces share the room-side storage implementation.
 */
public class TileEntityTunnel extends TileEntityInterface {

    private String originalBlockName;
    private int originalBlockMeta;

    public void setOriginalBlock(Block block, int meta) {
        originalBlockName = block == null ? null : Block.blockRegistry.getNameForObject(block);
        originalBlockMeta = meta;
    }

    public Block getOriginalBlock() {
        return originalBlockName == null ? null : Block.getBlockFromName(originalBlockName);
    }

    public int getOriginalBlockMeta() {
        return originalBlockMeta;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        originalBlockName = tag.hasKey("originalBlock") ? tag.getString("originalBlock") : null;
        originalBlockMeta = tag.getInteger("originalBlockMeta");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (originalBlockName != null) {
            tag.setString("originalBlock", originalBlockName);
            tag.setInteger("originalBlockMeta", originalBlockMeta);
        }
    }

    @Override
    public String getInventoryName() {
        return hasCustomName() ? getCustomName() : Names.Containers.TUNNEL;
    }
}
