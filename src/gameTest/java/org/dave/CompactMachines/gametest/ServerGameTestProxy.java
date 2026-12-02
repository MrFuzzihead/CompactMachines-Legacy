package org.dave.CompactMachines.gametest;

/**
 * The dedicated server has no extra registration: {@link GameTestMod#onServerStarted} runs the assertions directly.
 */
public class ServerGameTestProxy implements GameTestProxy {

    @Override
    public void register() {}
}
