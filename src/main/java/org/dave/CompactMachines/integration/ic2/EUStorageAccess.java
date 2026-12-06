package org.dave.CompactMachines.integration.ic2;

/**
 * IC2-independent view of the EU buffer, so core tiles can load when IC2 is absent.
 */
public interface EUStorageAccess {

    double receiveEU(double maxReceive, boolean simulate);

    double extractEU(double maxExtract, boolean simulate);

    double getEUStored();

    double getEUCapacity();

    int getHoppingMode();

    boolean isAutoHoppingToInside();

    void setAutoHoppingToInside(boolean state);

    void setDirty();
}
