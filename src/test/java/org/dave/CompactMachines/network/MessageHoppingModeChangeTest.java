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
    public void malformedCoordinateIsRejectedBeforeQueueing() {
        MessageHoppingModeChange message = new MessageHoppingModeChange(-1, 0, 0);
        message.onMessage(message, contextWithPlayer());

        Assert.assertEquals(0, ServerThreadExecutor.pendingTasks());
    }

    @Test
    public void malformedSideAndModeAreRejectedBeforeQueueing() {
        MessageHoppingModeChange badSide = new MessageHoppingModeChange(1, 6, 0);
        badSide.onMessage(badSide, contextWithPlayer());
        MessageHoppingModeChange badMode = new MessageHoppingModeChange(1, 0, 9);
        badMode.onMessage(badMode, contextWithPlayer());

        Assert.assertEquals(0, ServerThreadExecutor.pendingTasks());
    }
}
