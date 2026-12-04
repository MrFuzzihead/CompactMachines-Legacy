package org.dave.CompactMachines.tileentity;

import org.dave.CompactMachines.reference.Names;

/**
 * A configurable wall port. It is intentionally an interface tile subclass so all existing item, fluid, energy, gas
 * and optional-mod interfaces share the room-side storage implementation.
 */
public class TileEntityTunnel extends TileEntityInterface {

    @Override
    public String getInventoryName() {
        return hasCustomName() ? getCustomName() : Names.Containers.TUNNEL;
    }
}
