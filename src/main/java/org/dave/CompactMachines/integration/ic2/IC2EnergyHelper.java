package org.dave.CompactMachines.integration.ic2;

import net.minecraftforge.common.MinecraftForge;

import ic2.api.energy.event.EnergyTileLoadEvent;
import ic2.api.energy.event.EnergyTileUnloadEvent;
import ic2.api.energy.tile.IEnergyTile;

/**
 * IC2-facing bridge. Kept separate so non-IC2 runtime profiles do not load the IC2 API classes.
 */
public final class IC2EnergyHelper {

    // LV is the safest default for basic IC2 tin/copper cable setups. Higher-tier sources can still feed it.
    private static final int TIER = 1;
    public static final int MAX_CABLE_TIER = 4;

    private IC2EnergyHelper() {}

    public static void load(IEnergyTile tile) {
        MinecraftForge.EVENT_BUS.post(new EnergyTileLoadEvent(tile));
    }

    public static void unload(IEnergyTile tile) {
        MinecraftForge.EVENT_BUS.post(new EnergyTileUnloadEvent(tile));
    }

    public static int tier() {
        return TIER;
    }

    public static boolean canAccept(EUStorageAccess storage, boolean inside) {
        if (storage == null) {
            return false;
        }
        int mode = storage.getHoppingMode();
        if (mode == 4) {
            return true;
        }
        return inside ? mode == 2 || mode == 3 : mode == 1 || mode == 3;
    }

    public static boolean canEmit(EUStorageAccess storage, boolean inside) {
        if (storage == null) {
            return false;
        }
        int mode = storage.getHoppingMode();
        if (mode == 4) {
            return storage.getEUStored() > 0.0D;
        }
        boolean auto = storage.isAutoHoppingToInside();
        return inside ? (mode == 1 || (mode == 3 && auto)) && storage.getEUStored() > 0.0D
            : (mode == 2 || (mode == 3 && !auto)) && storage.getEUStored() > 0.0D;
    }

    public static double receive(EUStorageAccess storage, double amount, boolean inside, boolean simulate) {
        if (!canAccept(storage, inside)) {
            return 0.0D;
        }
        if (!simulate) {
            storage.setAutoHoppingToInside(!inside);
            storage.setDirty();
        }
        return storage.receiveEU(amount, simulate);
    }

    public static double extract(EUStorageAccess storage, double amount, boolean inside, boolean simulate) {
        if (!canEmit(storage, inside)) {
            return 0.0D;
        }
        return storage.extractEU(amount, simulate);
    }
}
