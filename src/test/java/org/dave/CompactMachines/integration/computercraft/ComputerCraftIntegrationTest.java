package org.dave.CompactMachines.integration.computercraft;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.testutil.FakeWorld;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.network.IWiredNetworkBridge;

public class ComputerCraftIntegrationTest {

    private boolean originalCcAvailable;
    private boolean originalEnabled;

    @Before
    public void rememberState() {
        originalCcAvailable = Reference.CC_AVAILABLE;
        originalEnabled = ConfigurationHandler.enableIntegrationComputerCraft;
        Reference.CC_AVAILABLE = false;
        ConfigurationHandler.enableIntegrationComputerCraft = true;
    }

    @After
    public void restoreState() {
        Reference.CC_AVAILABLE = originalCcAvailable;
        ConfigurationHandler.enableIntegrationComputerCraft = originalEnabled;
    }

    @Test
    public void integrationNoOpsWhenComputerCraftIsUnavailable() {
        TileEntityTunnel tunnel = tunnelWithWorld();
        TileEntity first = Mockito.mock(TileEntity.class);
        TileEntity second = Mockito.mock(TileEntity.class);
        TestBridge bridge = new TestBridge();

        ComputerCraftIntegration.reconcile(tunnel);
        Assert.assertNull(ComputerCraftIntegration.createBridge(first, second, ForgeDirection.UP, ForgeDirection.DOWN));
        Assert.assertFalse(ComputerCraftIntegration.isBridgeValid(bridge));
        ComputerCraftIntegration.detachBridge(bridge);
        ComputerCraftIntegration.detach(tunnel);

        Assert.assertNull(tunnel.getComputerCraftBridge());
        Assert.assertFalse(bridge.detached);
    }

    @Test
    public void invalidOrIdenticalEndpointsAreRejected() {
        Reference.CC_AVAILABLE = true;
        TileEntity first = Mockito.mock(TileEntity.class);
        TileEntity second = Mockito.mock(TileEntity.class);

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class)) {
            Assert.assertNull(
                ComputerCraftIntegration.createBridge(null, second, ForgeDirection.UP, ForgeDirection.DOWN));
            Assert
                .assertNull(ComputerCraftIntegration.createBridge(first, null, ForgeDirection.UP, ForgeDirection.DOWN));
            Assert.assertNull(
                ComputerCraftIntegration.createBridge(first, first, ForgeDirection.UP, ForgeDirection.DOWN));

            Mockito.when(first.isInvalid())
                .thenReturn(true);
            Assert.assertNull(
                ComputerCraftIntegration.createBridge(first, second, ForgeDirection.UP, ForgeDirection.DOWN));
            api.verifyNoInteractions();
        }
    }

    @Test
    public void reconcileCreatesReusesAndReplacesABridge() {
        Reference.CC_AVAILABLE = true;
        TestBridge firstBridge = new TestBridge();
        TestBridge secondBridge = new TestBridge();
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);
        TileEntityTunnel tunnel = tunnelWithWorld();

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class);
            MockedStatic<TunnelLinkResolver> resolver = Mockito.mockStatic(TunnelLinkResolver.class)) {
            api.when(
                () -> ComputerCraftAPI.createWiredNetworkBridge(
                    Mockito.any(TileEntity.class),
                    Mockito.any(TileEntity.class),
                    Mockito.any(ForgeDirection.class),
                    Mockito.any(ForgeDirection.class)))
                .thenReturn(firstBridge, secondBridge);
            resolver.when(() -> TunnelLinkResolver.getInsideTile(tunnel))
                .thenReturn(inside);
            resolver.when(() -> TunnelLinkResolver.getOutsideTile(tunnel))
                .thenReturn(outside);

            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertSame(firstBridge, tunnel.getComputerCraftBridge());
            Assert.assertSame(inside, tunnel.getComputerCraftInsideEndpoint());
            Assert.assertSame(outside, tunnel.getComputerCraftOutsideEndpoint());
            Assert.assertFalse(tunnel.isComputerCraftBridgeDirty());

            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertSame(firstBridge, tunnel.getComputerCraftBridge());

            tunnel.markComputerCraftBridgeDirty();
            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertSame(firstBridge, tunnel.getComputerCraftBridge());

            firstBridge.valid = false;
            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertTrue(firstBridge.detached);
            Assert.assertSame(secondBridge, tunnel.getComputerCraftBridge());
        }
    }

    @Test
    public void visualFacesPointFromEachEndpointCableTowardTheWall() {
        Reference.CC_AVAILABLE = true;
        TestBridge bridge = new TestBridge();
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);
        TileEntityTunnel tunnel = tunnelWithWorld();
        tunnel.side = ForgeDirection.NORTH.ordinal();

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class);
            MockedStatic<TunnelLinkResolver> resolver = Mockito.mockStatic(TunnelLinkResolver.class)) {
            api.when(
                () -> ComputerCraftAPI.createWiredNetworkBridge(
                    Mockito.any(TileEntity.class),
                    Mockito.any(TileEntity.class),
                    Mockito.any(ForgeDirection.class),
                    Mockito.any(ForgeDirection.class)))
                .thenReturn(bridge);
            resolver.when(() -> TunnelLinkResolver.getInsideTile(tunnel))
                .thenReturn(inside);
            resolver.when(() -> TunnelLinkResolver.getOutsideTile(tunnel))
                .thenReturn(outside);

            ComputerCraftIntegration.reconcile(tunnel);

            api.verify(
                () -> ComputerCraftAPI
                    .createWiredNetworkBridge(inside, outside, ForgeDirection.NORTH, ForgeDirection.SOUTH));
        }
    }

    @Test
    public void dirtyEndpointChangeRebuildsTheBridge() {
        Reference.CC_AVAILABLE = true;
        TestBridge firstBridge = new TestBridge();
        TestBridge replacementBridge = new TestBridge();
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);
        TileEntity replacement = Mockito.mock(TileEntity.class);
        TileEntityTunnel tunnel = tunnelWithWorld();

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class);
            MockedStatic<TunnelLinkResolver> resolver = Mockito.mockStatic(TunnelLinkResolver.class)) {
            api.when(
                () -> ComputerCraftAPI.createWiredNetworkBridge(
                    Mockito.any(TileEntity.class),
                    Mockito.any(TileEntity.class),
                    Mockito.any(ForgeDirection.class),
                    Mockito.any(ForgeDirection.class)))
                .thenReturn(firstBridge, replacementBridge);
            resolver.when(() -> TunnelLinkResolver.getInsideTile(tunnel))
                .thenReturn(inside);
            resolver.when(() -> TunnelLinkResolver.getOutsideTile(tunnel))
                .thenReturn(outside);
            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertSame(firstBridge, tunnel.getComputerCraftBridge());

            resolver.when(() -> TunnelLinkResolver.getInsideTile(tunnel))
                .thenReturn(replacement);
            tunnel.markComputerCraftBridgeDirty();
            ComputerCraftIntegration.reconcile(tunnel);

            Assert.assertTrue(firstBridge.detached);
            Assert.assertSame(replacement, tunnel.getComputerCraftInsideEndpoint());
            Assert.assertSame(replacementBridge, tunnel.getComputerCraftBridge());
        }
    }

    @Test
    public void invalidEndpointDetachesWithoutRebuilding() {
        Reference.CC_AVAILABLE = true;
        TestBridge bridge = new TestBridge();
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);
        TileEntityTunnel tunnel = tunnelWithWorld();

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class);
            MockedStatic<TunnelLinkResolver> resolver = Mockito.mockStatic(TunnelLinkResolver.class)) {
            api.when(
                () -> ComputerCraftAPI.createWiredNetworkBridge(
                    Mockito.any(TileEntity.class),
                    Mockito.any(TileEntity.class),
                    Mockito.any(ForgeDirection.class),
                    Mockito.any(ForgeDirection.class)))
                .thenReturn(bridge);
            resolver.when(() -> TunnelLinkResolver.getInsideTile(tunnel))
                .thenReturn(inside);
            resolver.when(() -> TunnelLinkResolver.getOutsideTile(tunnel))
                .thenReturn(outside);
            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertSame(bridge, tunnel.getComputerCraftBridge());

            Mockito.when(inside.isInvalid())
                .thenReturn(true);
            ComputerCraftIntegration.reconcile(tunnel);

            Assert.assertTrue(bridge.detached);
            Assert.assertNull(tunnel.getComputerCraftBridge());
            Assert.assertEquals(ComputerCraftIntegration.RETRY_INTERVAL_TICKS, tunnel.getComputerCraftRetryCooldown());
        }
    }

    @Test
    public void bridgeCreationFailureRetriesAfterTheCooldown() {
        Reference.CC_AVAILABLE = true;
        TestBridge bridge = new TestBridge();
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);
        TileEntityTunnel tunnel = tunnelWithWorld();

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class);
            MockedStatic<TunnelLinkResolver> resolver = Mockito.mockStatic(TunnelLinkResolver.class)) {
            api.when(
                () -> ComputerCraftAPI.createWiredNetworkBridge(
                    Mockito.any(TileEntity.class),
                    Mockito.any(TileEntity.class),
                    Mockito.any(ForgeDirection.class),
                    Mockito.any(ForgeDirection.class)))
                .thenThrow(new IllegalStateException("fixture create failure"))
                .thenReturn(bridge);
            resolver.when(() -> TunnelLinkResolver.getInsideTile(tunnel))
                .thenReturn(inside);
            resolver.when(() -> TunnelLinkResolver.getOutsideTile(tunnel))
                .thenReturn(outside);

            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertNull(tunnel.getComputerCraftBridge());
            Assert.assertEquals(ComputerCraftIntegration.RETRY_INTERVAL_TICKS, tunnel.getComputerCraftRetryCooldown());

            tunnel.setComputerCraftRetryCooldown(1);
            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertEquals(0, tunnel.getComputerCraftRetryCooldown());
            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertSame(bridge, tunnel.getComputerCraftBridge());
        }
    }

    @Test
    public void bridgeApiFailuresAreContained() {
        Reference.CC_AVAILABLE = true;
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);
        ThrowingBridge bridge = new ThrowingBridge();

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class)) {
            api.when(
                () -> ComputerCraftAPI.createWiredNetworkBridge(
                    Mockito.any(TileEntity.class),
                    Mockito.any(TileEntity.class),
                    Mockito.any(ForgeDirection.class),
                    Mockito.any(ForgeDirection.class)))
                .thenThrow(new IllegalStateException("fixture create failure"));

            Assert.assertNull(
                ComputerCraftIntegration.createBridge(inside, outside, ForgeDirection.UP, ForgeDirection.DOWN));
            Assert.assertFalse(ComputerCraftIntegration.isBridgeValid(bridge));
            ComputerCraftIntegration.detachBridge(bridge);
        }
    }

    @Test
    public void detachReleasesAnActiveBridge() {
        Reference.CC_AVAILABLE = true;
        TestBridge bridge = new TestBridge();
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);
        TileEntityTunnel tunnel = tunnelWithWorld();

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class);
            MockedStatic<TunnelLinkResolver> resolver = Mockito.mockStatic(TunnelLinkResolver.class)) {
            api.when(
                () -> ComputerCraftAPI.createWiredNetworkBridge(
                    Mockito.any(TileEntity.class),
                    Mockito.any(TileEntity.class),
                    Mockito.any(ForgeDirection.class),
                    Mockito.any(ForgeDirection.class)))
                .thenReturn(bridge);
            resolver.when(() -> TunnelLinkResolver.getInsideTile(tunnel))
                .thenReturn(inside);
            resolver.when(() -> TunnelLinkResolver.getOutsideTile(tunnel))
                .thenReturn(outside);
            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertSame(bridge, tunnel.getComputerCraftBridge());

            ComputerCraftIntegration.detach(tunnel);

            Assert.assertTrue(bridge.detached);
            Assert.assertNull(tunnel.getComputerCraftBridge());
            Assert.assertTrue(tunnel.isComputerCraftBridgeDirty());
        }
    }

    @Test
    public void disablingTheConfigDetachesAnExistingBridge() {
        Reference.CC_AVAILABLE = true;
        TestBridge bridge = new TestBridge();
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);
        TileEntityTunnel tunnel = tunnelWithWorld();

        try (MockedStatic<ComputerCraftAPI> api = Mockito.mockStatic(ComputerCraftAPI.class);
            MockedStatic<TunnelLinkResolver> resolver = Mockito.mockStatic(TunnelLinkResolver.class)) {
            api.when(
                () -> ComputerCraftAPI.createWiredNetworkBridge(
                    Mockito.any(TileEntity.class),
                    Mockito.any(TileEntity.class),
                    Mockito.any(ForgeDirection.class),
                    Mockito.any(ForgeDirection.class)))
                .thenReturn(bridge);
            resolver.when(() -> TunnelLinkResolver.getInsideTile(tunnel))
                .thenReturn(inside);
            resolver.when(() -> TunnelLinkResolver.getOutsideTile(tunnel))
                .thenReturn(outside);

            ComputerCraftIntegration.reconcile(tunnel);
            Assert.assertSame(bridge, tunnel.getComputerCraftBridge());

            ConfigurationHandler.enableIntegrationComputerCraft = false;
            ComputerCraftIntegration.reconcile(tunnel);

            Assert.assertTrue(bridge.detached);
            Assert.assertNull(tunnel.getComputerCraftBridge());
            Assert.assertTrue(tunnel.isComputerCraftBridgeDirty());
        }
    }

    @Test
    public void tunnelBridgeStateMutatorsAndDirtyFlags() {
        TileEntityTunnel tunnel = new TileEntityTunnel();
        TileEntity inside = Mockito.mock(TileEntity.class);
        TileEntity outside = Mockito.mock(TileEntity.class);

        tunnel.setComputerCraftBridgeDirty(false);
        tunnel.setSide(2);
        Assert.assertTrue(tunnel.isComputerCraftBridgeDirty());

        tunnel.setComputerCraftBridgeDirty(false);
        tunnel.setCoords(4);
        Assert.assertTrue(tunnel.isComputerCraftBridgeDirty());

        tunnel.setComputerCraftBridgeDirty(false);
        tunnel.setCoordSide(5, 2);
        Assert.assertTrue(tunnel.isComputerCraftBridgeDirty());

        tunnel.setComputerCraftBridgeState("bridge", inside, outside);
        Assert.assertEquals("bridge", tunnel.getComputerCraftBridge());
        Assert.assertSame(inside, tunnel.getComputerCraftInsideEndpoint());
        Assert.assertSame(outside, tunnel.getComputerCraftOutsideEndpoint());
        tunnel.clearComputerCraftBridgeState();
        Assert.assertNull(tunnel.getComputerCraftBridge());
        Assert.assertNull(tunnel.getComputerCraftInsideEndpoint());
        Assert.assertNull(tunnel.getComputerCraftOutsideEndpoint());
    }

    private static TileEntityTunnel tunnelWithWorld() {
        TileEntityTunnel tunnel = new TileEntityTunnel();
        tunnel.setWorldObj(FakeWorld.withDimension(0));
        tunnel.coords = 0;
        tunnel.side = 0;
        return tunnel;
    }

    private static class TestBridge implements IWiredNetworkBridge {

        private boolean valid = true;
        private boolean detached;

        @Override
        public boolean isValid() {
            return valid && !detached;
        }

        @Override
        public void detach() {
            detached = true;
        }
    }

    private static class ThrowingBridge implements IWiredNetworkBridge {

        @Override
        public boolean isValid() {
            throw new IllegalStateException("fixture validity failure");
        }

        @Override
        public void detach() {
            throw new IllegalStateException("fixture detach failure");
        }
    }
}
