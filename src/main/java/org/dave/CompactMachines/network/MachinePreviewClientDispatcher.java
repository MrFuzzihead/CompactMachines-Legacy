package org.dave.CompactMachines.network;

/**
 * Common-side indirection for the client-only machine preview overlay.
 */
public final class MachinePreviewClientDispatcher {

    public interface Handler {

        void apply(MessageMachinePreviewResponse response);
    }

    private static Handler handler;

    private MachinePreviewClientDispatcher() {}

    public static void setHandler(Handler newHandler) {
        handler = newHandler;
    }

    public static void apply(MessageMachinePreviewResponse response) {
        Handler current = handler;
        if (current != null) {
            current.apply(response);
        }
    }
}
