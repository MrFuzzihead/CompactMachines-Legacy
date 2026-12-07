package org.dave.CompactMachines.integration;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.dave.CompactMachines.handler.SharedStorageHandler;

public abstract class AbstractTransferStorage extends AbstractBufferedStorage {

    protected int max_cooldown = 20;
    private int cooldown = 0;

    public AbstractTransferStorage(SharedStorageHandler storageHandler, int coord, int side) {
        super(storageHandler, coord, side);
    }

    @Override
    public NBTTagCompound saveToTag() {
        return new NBTTagCompound();
    }

    @Override
    public void loadFromTag(NBTTagCompound tag) {}

    public void hoppingTick(TileEntity target, boolean useOppositeSide) {
        if (cooldown == max_cooldown) {
            cooldown = 0;
        } else {
            cooldown++;
            return;
        }

        hopToTileEntity(target, useOppositeSide);
    }

    public abstract void hopToTileEntity(TileEntity target, boolean useOppositeSide);
}
