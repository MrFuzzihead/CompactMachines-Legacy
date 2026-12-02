package org.dave.CompactMachines.gametest;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Runs the client assertions once the client has finished starting and has a screen to draw.
 *
 * <p>
 * A fixed warm-up is used instead of waiting for a world: the client harness checks registrations (renderers, config
 * GUI, proxies), not world behaviour, so it must also work on a fresh profile that never joins a world.
 * </p>
 */
@SideOnly(Side.CLIENT)
public class ClientGameTestHook {

    private static final int WARMUP_TICKS = 60;
    private static final int TIMEOUT_TICKS = 400;

    private int ticks;
    private boolean ran;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ran) {
            return;
        }

        ticks++;
        Minecraft minecraft = Minecraft.getMinecraft();
        boolean ready = ticks >= WARMUP_TICKS && minecraft != null && minecraft.currentScreen != null;
        if (!ready && ticks < TIMEOUT_TICKS) {
            return;
        }

        ran = true;
        try {
            ClientGameTests.runAll();
            GameTestSupport.finish("client");
        } catch (Throwable t) {
            GameTestSupport.abort("client", t);
        }
    }
}
