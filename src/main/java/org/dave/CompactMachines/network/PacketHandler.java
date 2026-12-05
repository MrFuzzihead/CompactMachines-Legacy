package org.dave.CompactMachines.network;

import org.dave.CompactMachines.reference.Reference;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public class PacketHandler {

    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE
        .newSimpleChannel(Reference.MOD_ID.toLowerCase());

    public static void init() {
        INSTANCE.registerMessage(MessageHoppingModeChange.class, MessageHoppingModeChange.class, 1, Side.SERVER);
        INSTANCE.registerMessage(MessagePlayerRotation.class, MessagePlayerRotation.class, 2, Side.CLIENT);
        INSTANCE.registerMessage(MessageConfiguration.class, MessageConfiguration.class, 3, Side.CLIENT);
        INSTANCE.registerMessage(MessageMachineAccessRequest.class, MessageMachineAccessRequest.class, 4, Side.SERVER);
        INSTANCE.registerMessage(MessageMachineAccessAction.class, MessageMachineAccessAction.class, 5, Side.SERVER);
        INSTANCE
            .registerMessage(MessageMachineAccessResponse.class, MessageMachineAccessResponse.class, 6, Side.CLIENT);
        INSTANCE.registerMessage(MessageMachinePositions.class, MessageMachinePositions.class, 7, Side.CLIENT);
        INSTANCE
            .registerMessage(MessageMachinePreviewRequest.class, MessageMachinePreviewRequest.class, 8, Side.SERVER);
        INSTANCE
            .registerMessage(MessageMachinePreviewResponse.class, MessageMachinePreviewResponse.class, 9, Side.CLIENT);
    }

}
