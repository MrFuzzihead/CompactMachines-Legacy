package org.dave.CompactMachines.integration.computercraft;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;
import org.dave.CompactMachines.utility.LogHelper;

import cpw.mods.fml.common.Optional;
import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.network.IWiredNetworkBridge;

/**
 * Optional ComputerCraft wired-network passthrough. All calls are gated by {@link Reference#CC_AVAILABLE} and
 * annotated with {@link Optional.Method} so an absent or older ComputerCraft build cannot load this class.
 */
public final class ComputerCraftIntegration {

    public static final int RETRY_INTERVAL_TICKS = 10;

    private static boolean invocationFailureLogged;

    private ComputerCraftIntegration() {}

    public static boolean isEnabled() {
        return Reference.CC_AVAILABLE && ConfigurationHandler.enableIntegrationComputerCraft;
    }

    /**
     * Reconciles the tunnel's single wired-network bridge. Runs on the server thread only and performs no world
     * lookups while an existing bridge stays valid and the tunnel is not marked dirty.
     */
    @Optional.Method(modid = "ComputerCraft")
    public static void reconcile(TileEntityTunnel tunnel) {
        if (tunnel == null || tunnel.getWorldObj() == null || tunnel.getWorldObj().isRemote) {
            return;
        }

        if (!isEnabled()) {
            detach(tunnel);
            return;
        }

        Object bridgeObject = tunnel.getComputerCraftBridge();
        if (bridgeObject instanceof IWiredNetworkBridge) {
            IWiredNetworkBridge bridge = (IWiredNetworkBridge) bridgeObject;
            TileEntity inside = tunnel.getComputerCraftInsideEndpoint();
            TileEntity outside = tunnel.getComputerCraftOutsideEndpoint();
            boolean endpointsPresent = isUsableEndpointPair(inside, outside);

            if (tunnel.isComputerCraftBridgeDirty()) {
                if (endpointsPresent && isBridgeValid(bridge)) {
                    TileEntity currentInside = TunnelLinkResolver.getInsideTile(tunnel);
                    TileEntity currentOutside = TunnelLinkResolver.getOutsideTile(tunnel);
                    if (currentInside == inside && currentOutside == outside) {
                        tunnel.setComputerCraftBridgeDirty(false);
                        tunnel.setComputerCraftRetryCooldown(0);
                        return;
                    }
                }
            } else if (endpointsPresent && isBridgeValid(bridge)) {
                return;
            }

            detachBridge(bridge);
            tunnel.clearComputerCraftBridgeState();
            tunnel.markComputerCraftBridgeDirty();
            tunnel.setComputerCraftRetryCooldown(0);
        } else if (bridgeObject != null) {
            tunnel.clearComputerCraftBridgeState();
            tunnel.markComputerCraftBridgeDirty();
            tunnel.setComputerCraftRetryCooldown(0);
        }

        boolean shouldAttempt = tunnel.isComputerCraftBridgeDirty() || tunnel.getComputerCraftRetryCooldown() <= 0;
        if (!shouldAttempt) {
            tunnel.setComputerCraftRetryCooldown(tunnel.getComputerCraftRetryCooldown() - 1);
            return;
        }

        TileEntity inside = TunnelLinkResolver.getInsideTile(tunnel);
        TileEntity outside = TunnelLinkResolver.getOutsideTile(tunnel);
        if (isUsableEndpointPair(inside, outside)) {
            ForgeDirection insideFace = ForgeDirection.getOrientation(tunnel.side);
            ForgeDirection outsideFace = insideFace.getOpposite();
            IWiredNetworkBridge newBridge = createBridge(inside, outside, insideFace, outsideFace);
            if (newBridge != null) {
                LogHelper.info(
                    "ComputerCraft wired-network bridge attached for room " + tunnel.coords + " side " + tunnel.side);
                tunnel.setComputerCraftBridgeState(newBridge, inside, outside);
                tunnel.setComputerCraftBridgeDirty(false);
                tunnel.setComputerCraftRetryCooldown(0);
                return;
            }
        }

        tunnel.setComputerCraftBridgeDirty(false);
        tunnel.setComputerCraftRetryCooldown(RETRY_INTERVAL_TICKS);
    }

    @Optional.Method(modid = "ComputerCraft")
    public static void detach(TileEntityTunnel tunnel) {
        if (tunnel == null) {
            return;
        }
        Object bridge = tunnel.getComputerCraftBridge();
        if (bridge instanceof IWiredNetworkBridge) {
            LogHelper
                .info("ComputerCraft wired-network bridge detached for room " + tunnel.coords + " side " + tunnel.side);
            detachBridge((IWiredNetworkBridge) bridge);
        }
        if (bridge != null) {
            tunnel.clearComputerCraftBridgeState();
        }
        tunnel.markComputerCraftBridgeDirty();
    }

    @Optional.Method(modid = "ComputerCraft")
    public static IWiredNetworkBridge createBridge(TileEntity inside, TileEntity outside, ForgeDirection insideFace,
        ForgeDirection outsideFace) {
        if (!Reference.CC_AVAILABLE || !isUsableEndpointPair(inside, outside)) {
            return null;
        }

        try {
            return ComputerCraftAPI.createWiredNetworkBridge(inside, outside, insideFace, outsideFace);
        } catch (Throwable t) {
            logInvocationFailure("createWiredNetworkBridge", t);
            return null;
        }
    }

    @Optional.Method(modid = "ComputerCraft")
    public static boolean isBridgeValid(IWiredNetworkBridge bridge) {
        if (bridge == null || !Reference.CC_AVAILABLE) {
            return false;
        }

        try {
            return bridge.isValid();
        } catch (Throwable t) {
            logInvocationFailure("isValid", t);
            return false;
        }
    }

    @Optional.Method(modid = "ComputerCraft")
    public static void detachBridge(IWiredNetworkBridge bridge) {
        if (bridge == null || !Reference.CC_AVAILABLE) {
            return;
        }

        try {
            bridge.detach();
        } catch (Throwable t) {
            logInvocationFailure("detach", t);
        }
    }

    private static boolean isUsableEndpointPair(TileEntity inside, TileEntity outside) {
        return inside != null && outside != null && inside != outside && !inside.isInvalid() && !outside.isInvalid();
    }

    private static void logInvocationFailure(String method, Throwable cause) {
        if (!invocationFailureLogged) {
            invocationFailureLogged = true;
            LogHelper.warn(
                "ComputerCraft wired network bridge call " + method + " failed; ignoring further errors: " + cause);
        }
    }
}
