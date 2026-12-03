package org.dave.CompactMachines.api;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Implemented by blocks that expose their counterpart on the other side of a Compact Machine face.
 *
 * <p>
 * The data is server-side only. On a machine block the returned position is the interface inside the machine
 * dimension; callers that need the outside block should use the corresponding interface/tunnel implementation.
 * </p>
 */
public interface IRemoteBlockProvider {

    /**
     * Returns the connected block position for a face, or {@code null} if that face is not connected.
     */
    ChunkCoordinates getConnectedBlockPosition(ForgeDirection side);

    /**
     * Returns the dimension containing the connected block, or {@code 0} when no block is connected.
     */
    int getConnectedDimensionId(ForgeDirection side);

    /**
     * Convenience accessor for the connected block's world. Do not call this on the client.
     */
    default WorldServer getConnectedDimension(ForgeDirection side) {
        int dimensionId = getConnectedDimensionId(side);
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || getConnectedBlockPosition(side) == null) {
            return null;
        }
        return server.worldServerForDimension(dimensionId);
    }
}
