package org.dave.CompactMachines.integration.ic2;

import net.minecraftforge.common.MinecraftForge;

import ic2.api.energy.event.EnergyTileLoadEvent;
import ic2.api.energy.event.EnergyTileUnloadEvent;
import ic2.api.energy.tile.IEnergyTile;

/**
 * IC2-facing bridge. Kept separate so non-IC2 runtime profiles do not load the IC2 API classes.
 */
public final class IC2EnergyHelper {

    // Glass fibre cable is the highest tier supported by the passthrough cable handoff.
    public static final int MAX_CABLE_TIER = 4;

    private IC2EnergyHelper() {}

    public static void load(IEnergyTile tile) {
        MinecraftForge.EVENT_BUS.post(new EnergyTileLoadEvent(tile));
    }

    public static void unload(IEnergyTile tile) {
        MinecraftForge.EVENT_BUS.post(new EnergyTileUnloadEvent(tile));
    }
}
