package org.dave.CompactMachines.gametest;

import net.minecraft.server.MinecraftServer;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;

/**
 * Test-only mod: a separate, non-shipped {@code @Mod} that asserts Compact Machines works against the real game.
 *
 * <p>
 * It lives in the {@code gameTest} source set and is only put on the classpath by {@code ./gradlew gameTestServer}
 * or {@code ./gradlew gameTestClient} (or by passing {@code -PgameTest} to a run task). It never reaches the
 * published jar.
 * </p>
 *
 * <p>
 * The server harness runs at {@link FMLServerStartedEvent}, where the overworld and the machine dimension exist and
 * block mutations are legal without a tick-loop hand-off. The client harness waits for the client to reach its first
 * screen and then asserts the client-only registrations; see {@link ClientGameTests}.
 * </p>
 */
@Mod(
    modid = GameTestMod.MOD_ID,
    name = "Compact Machines Game Tests",
    version = "1.0",
    acceptableRemoteVersions = "*",
    dependencies = "required-after:CompactMachines")
public class GameTestMod {

    public static final String MOD_ID = "compactmachinesgametest";

    @SidedProxy(
        clientSide = "org.dave.CompactMachines.gametest.ClientGameTestProxy",
        serverSide = "org.dave.CompactMachines.gametest.ServerGameTestProxy")
    public static GameTestProxy proxy;

    private boolean serverRan;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.register();
    }

    @Mod.EventHandler
    public void onServerStarted(FMLServerStartedEvent event) {
        // On a client this event fires for an integrated server as well; the client harness owns that lifecycle.
        if (MinecraftServer.getServer() == null || FMLCommonHandler.instance()
            .getSide()
            .isClient()) {
            return;
        }
        if (serverRan) {
            return;
        }
        serverRan = true;

        try {
            ServerGameTests.runAll();
            GameTestSupport.finish("server");
        } catch (Throwable t) {
            GameTestSupport.abort("server", t);
        }
    }
}
