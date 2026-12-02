package org.dave.CompactMachines.gametest;

/**
 * Side-specific registration for the game-test harness. Kept behind FML's sided proxy so the dedicated server never
 * loads a class that references client-only Minecraft code.
 */
public interface GameTestProxy {

    void register();
}
