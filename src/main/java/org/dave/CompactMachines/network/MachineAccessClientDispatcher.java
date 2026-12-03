package org.dave.CompactMachines.network;

/**
 * Common-side indirection for the client-only machine access screen.
 */
public final class MachineAccessClientDispatcher {

    public interface Handler {

        void apply(MessageMachineAccessResponse response);
    }

    private static Handler handler;

    private MachineAccessClientDispatcher() {}

    public static void setHandler(Handler newHandler) {
        handler = newHandler;
    }

    public static void apply(MessageMachineAccessResponse response) {
        Handler current = handler;
        if (current != null) {
            current.apply(response);
        }
    }
}
