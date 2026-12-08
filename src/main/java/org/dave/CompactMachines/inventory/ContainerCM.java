package org.dave.CompactMachines.inventory;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;

public abstract class ContainerCM extends Container {

    protected final int PLAYER_INVENTORY_ROWS = 3;
    protected final int PLAYER_INVENTORY_COLUMNS = 9;

    private final Map<ICrafting, int[]> sentProgressValues = new IdentityHashMap<ICrafting, int[]>();

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        // A new listener needs the current non-zero values; clearing the cache makes detectAndSendChanges send them
        // without retransmitting the full progress set every tick to existing listeners.
        sentProgressValues.remove(crafter);
        super.addCraftingToCrafters(crafter);
    }

    protected void sendProgress(ICrafting crafter, int id, int value) {
        if (id < 0 || id >= 128) {
            return;
        }

        int[] values = sentProgressValues.get(crafter);
        if (values == null) {
            values = new int[128];
            sentProgressValues.put(crafter, values);
        }

        if (values[id] != value) {
            values[id] = value;
            crafter.sendProgressBarUpdate(this, id, value);
        }
    }

    protected void sendProgressNow(ICrafting crafter, int id, int value) {
        if (id < 0 || id >= 128) {
            return;
        }

        int[] values = sentProgressValues.get(crafter);
        if (values == null) {
            values = new int[128];
            sentProgressValues.put(crafter, values);
        }

        values[id] = value;
        crafter.sendProgressBarUpdate(this, id, value);
    }

    @Override
    public boolean canInteractWith(EntityPlayer entityPlayer) {
        return true;
    }
}
