package org.dave.CompactMachines.gametest;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Registers the client tick hook that eventually runs {@link ClientGameTests}.
 */
@SideOnly(Side.CLIENT)
public class ClientGameTestProxy implements GameTestProxy {

    @Override
    public void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new ClientGameTestHook());
    }
}
