package org.dave.CompactMachines.network;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

import org.dave.CompactMachines.handler.ServerThreadExecutor;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class MessageMachineAccessTest {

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
    public void accessRequestsWithNegativeRoomsAreRejectedBeforeQueueing() {
        MessageMachineAccessRequest message = new MessageMachineAccessRequest(-1);
        message.onMessage(message, contextWithPlayer());

        Assert.assertEquals(0, ServerThreadExecutor.pendingTasks());
    }

    @Test
    public void malformedAccessActionsAreRejectedBeforeQueueing() {
        MessageMachineAccessAction badRoom = new MessageMachineAccessAction(
            -1,
            MessageMachineAccessAction.TOGGLE_LOCK,
            "");
        badRoom.onMessage(badRoom, contextWithPlayer());
        MessageMachineAccessAction badAction = new MessageMachineAccessAction(1, 99, "");
        badAction.onMessage(badAction, contextWithPlayer());

        Assert.assertEquals(0, ServerThreadExecutor.pendingTasks());
    }

    @Test
    public void accessResponseRoundTripsItsData() {
        MessageMachineAccessResponse original = new MessageMachineAccessResponse(
            7,
            "Owner",
            true,
            true,
            "",
            Arrays.asList("Alice", "Bob"));
        ByteBuf buffer = Unpooled.buffer();
        original.toBytes(buffer);

        MessageMachineAccessResponse restored = new MessageMachineAccessResponse();
        restored.fromBytes(buffer);

        Assert.assertEquals(7, restored.getRoomId());
        Assert.assertEquals("Owner", restored.getOwnerName());
        Assert.assertTrue(restored.isLocked());
        Assert.assertTrue(restored.canManage());
        Assert.assertEquals("", restored.getError());
        Assert.assertEquals(Arrays.asList("Alice", "Bob"), restored.getAllowlist());
    }
}
