package org.dave.CompactMachines.tileentity;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;

import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.machines.tools.RedstoneTunnelTools;

/**
 * One-directional redstone wall port. Input mode reads redstone from the overworld and emits it inside the room;
 * output mode reads redstone inside the room and exposes it on the overworld machine face.
 */
public class TileEntityRedstoneTunnel extends TileEntityCM {

    public int coords = -1;
    public int side = -1;
    private boolean output;
    private int lastOutputSignal = -1;
    private int lastInputSignal = -1;
    private String originalBlockName;
    private int originalBlockMeta;

    public void setCoordSide(int coords, int side) {
        this.coords = coords;
        this.side = side;
        markDirty();
    }

    public boolean isOutput() {
        return output;
    }

    public void toggleOutput() {
        output = !output;
        lastOutputSignal = -1;
        lastInputSignal = -1;
        markDirty();
    }

    @Override
    public void updateEntity() {
        super.updateEntity();

        if (worldObj == null || worldObj.isRemote || coords < 0 || side < 0 || side > 5) {
            return;
        }

        if (output) {
            if (updateOutputSignal(getInsideSignal(xCoord, yCoord, zCoord))) {
                RedstoneTunnelTools.notifyMachineNeighbors(coords);
            }
            return;
        }

        int signal = getSignal();
        if (signal != lastInputSignal) {
            lastInputSignal = signal;
            markDirty();
            worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, ModBlocks.redstonetunnel);
        }
    }

    public int getSignal() {
        if (output) {
            return 0;
        }
        return RedstoneTunnelTools.getOutsideSignal(coords, side);
    }

    public boolean updateOutputSignal(int signal) {
        if (lastOutputSignal == signal) {
            return false;
        }
        lastOutputSignal = signal;
        markDirty();
        return true;
    }

    public int getInsideSignal(int x, int y, int z) {
        return RedstoneTunnelTools.getInsideSignal(coords, side, new net.minecraft.util.ChunkCoordinates(x, y, z));
    }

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
        coords = tag.getInteger("coords");
        side = tag.getInteger("side");
        output = tag.getBoolean("output");
        lastOutputSignal = tag.hasKey("lastOutputSignal") ? tag.getInteger("lastOutputSignal") : -1;
        lastInputSignal = tag.hasKey("lastInputSignal") ? tag.getInteger("lastInputSignal") : -1;
        originalBlockName = tag.hasKey("originalBlock") ? tag.getString("originalBlock") : null;
        originalBlockMeta = tag.getInteger("originalBlockMeta");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("coords", coords);
        tag.setInteger("side", side);
        tag.setBoolean("output", output);
        tag.setInteger("lastOutputSignal", lastOutputSignal);
        tag.setInteger("lastInputSignal", lastInputSignal);
        if (originalBlockName != null) {
            tag.setString("originalBlock", originalBlockName);
            tag.setInteger("originalBlockMeta", originalBlockMeta);
        }
    }
}
