package org.dave.CompactMachines.integration.computercraft;

import dan200.computercraft.api.ComputerCraftAPI;

/** Isolated so ComputerCraft API classes are only loaded when ComputerCraft is present. */
public final class ComputerCraftIntegration {

    private ComputerCraftIntegration() {}

    public static void register() {
        ComputerCraftAPI.registerPeripheralProvider(new TunnelPeripheralProvider());
    }
}
