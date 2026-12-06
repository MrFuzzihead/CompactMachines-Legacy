package org.dave.CompactMachines.integration.ic2;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.dave.CompactMachines.integration.AbstractHoppingStorage;

public class EUSharedStorage extends AbstractHoppingStorage implements EUStorageAccess {

    protected double energy;

    public EUSharedStorage(SharedStorageHandler storageHandler, int coord, int side) {
        super(storageHandler, coord, side);
        max_cooldown = ConfigurationHandler.cooldownEU;
    }

    @Override
    public String type() {
        return "eu";
    }

    @Override
    public NBTTagCompound saveToTag() {
        NBTTagCompound compound = super.saveToTag();
        compound.setDouble("Energy", energy);
        return compound;
    }

    @Override
    public void loadFromTag(NBTTagCompound tag) {
        super.loadFromTag(tag);
        energy = Math.max(0.0D, Math.min(ConfigurationHandler.capacityEU, tag.getDouble("Energy")));
    }

    @Override
    public double receiveEU(double maxReceive, boolean simulate) {
        if (maxReceive <= 0.0D) {
            return 0.0D;
        }

        double received = Math.min(
            Math.max(0.0D, ConfigurationHandler.capacityEU - energy),
            Math.min(ConfigurationHandler.capacityEU, maxReceive));
        if (!simulate && received > 0.0D) {
            energy += received;
            setDirty();
        }
        return received;
    }

    @Override
    public double extractEU(double maxExtract, boolean simulate) {
        if (maxExtract <= 0.0D) {
            return 0.0D;
        }

        double extracted = Math.min(Math.max(0.0D, energy), Math.min(ConfigurationHandler.capacityEU, maxExtract));
        if (!simulate && extracted > 0.0D) {
            energy -= extracted;
            setDirty();
        }
        return extracted;
    }

    @Override
    public double getEUStored() {
        return energy;
    }

    @Override
    public double getEUCapacity() {
        return ConfigurationHandler.capacityEU;
    }

    /**
     * IC2's energy net performs the actual cable transfer. Keeping this as a no-op preserves the shared-buffer
     * mode/auto state without adding a parallel hopping implementation.
     */
    @Override
    public void hopToTileEntity(TileEntity tileEntity, boolean opposite) {}
}
