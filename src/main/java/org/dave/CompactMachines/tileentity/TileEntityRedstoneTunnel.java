package org.dave.CompactMachines.tileentity;

/**
 * Legacy redstone tunnel tile kept so old worlds and the deprecated redstone tunnel block still load. The universal
 * tunnel owns all redstone behavior now; this class only preserves the old tile registration/NBT shape.
 */
@Deprecated
public class TileEntityRedstoneTunnel extends TileEntityTunnel {
}
