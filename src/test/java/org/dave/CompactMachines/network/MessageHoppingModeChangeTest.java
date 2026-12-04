package org.dave.CompactMachines.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

import org.dave.CompactMachines.handler.ServerThreadExecutor;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;

public class MessageHoppingModeChangeTest {

    @After
    public void clearQueue() {
        ServerThreadExecutor.clear();
    }

    private static MessageContext contextWithPlayer() {
        NetHandlerPlayServer handler = Mockito.mock(NetHandlerPlayServer.class);
        handler.playerEntity = Mockito.mock(EntityPlayerMP.class);
        MessageContext context = Mockito.mock(MessageContext.class);
        Mockito.when(context.getServerHandler())
            .thenReturn(handler);
        return context;
    }

    @Test
    public void malformedModeIsRejectedBeforeQueueing() {
        MessageHoppingModeChange message = new MessageHoppingModeChange(0, 41, 0, 0, 2, 9);
        message.onMessage(message, contextWithPlayer());

        Assert.assertEquals(0, ServerThreadExecutor.pendingTasks());
    }

    @Test
    public void validChangeIsQueuedForTheServerThread() {
        MessageHoppingModeChange message = new MessageHoppingModeChange(0, 41, 0, 0, 2, 1);
        message.onMessage(message, contextWithPlayer());

        Assert.assertEquals(1, ServerThreadExecutor.pendingTasks());
    }
}
