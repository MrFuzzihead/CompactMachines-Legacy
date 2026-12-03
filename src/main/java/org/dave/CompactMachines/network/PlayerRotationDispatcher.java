package org.dave.CompactMachines.network;

/**
 * Common-side indirection for the client-only rotation handler. The dedicated server can load and register
 * {@link MessagePlayerRotation} without resolving any client Minecraft classes.
 */
public final class PlayerRotationDispatcher {

    public interface Handler {

        void apply(float yaw, float pitch);
    }

    private static Handler handler;

    private PlayerRotationDispatcher() {}

    public static void setHandler(Handler newHandler) {
        handler = newHandler;
    }

    public static void apply(float yaw, float pitch) {
        Handler current = handler;
        if (current != null) {
            current.apply(yaw, pitch);
        }
    }
}
