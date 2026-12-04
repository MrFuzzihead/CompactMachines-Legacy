package org.dave.CompactMachines.integration.redstoneflux;

/**
 * CoFH-independent view of the RF buffer, so the core tiles and storage facades can be loaded when CoFH is absent.
 */
public interface FluxStorageAccess {

    int receiveEnergy(int maxReceive, boolean simulate);

    int extractEnergy(int maxExtract, boolean simulate);

    int getEnergyStored();

    int getMaxEnergyStored();

    int getHoppingMode();

    void setAutoHoppingToInside(boolean state);

    void setDirty();
}
