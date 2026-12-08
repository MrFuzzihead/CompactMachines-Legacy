package org.dave.CompactMachines.tileentity;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;

import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

/**
 * Sided item view for the compact machine block. Slot ids are encoded per face so pipes can use the normal
 * {@link ISidedInventory} contract while the actual items live in the inventory adjacent to the matching wall tunnel.
 */
final class MachineItemProxy {

    private static final int SLOT_BASE = 64;
    private static final int SLOTS_PER_FACE = 64;

    private final TileEntityMachine machine;

    MachineItemProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    int getSizeInventory() {
        return SLOT_BASE + 6 * SLOTS_PER_FACE;
    }

    int[] getAccessibleSlotsFromSide(int side) {
        IInventory inventory = inventoryForFace(side);
        if (inventory == null) {
            // Keep the face discoverable while the tunnel's inside endpoint is empty; otherwise Thermal Dynamics
            // caches the machine face as a non-inventory and will not re-check when the endpoint appears.
            return TunnelLinkResolver.findTunnel(machine, side) == null ? new int[0] : new int[] { encode(side, 0) };
        }

        int[] localSlots = TunnelLinkResolver.accessibleLocalSlots(inventory, side);
        int[] encoded = new int[Math.min(localSlots.length, SLOTS_PER_FACE)];
        for (int i = 0; i < encoded.length; i++) {
            encoded[i] = encode(side, localSlots[i]);
        }
        return encoded;
    }

    ItemStack getStackInSlot(int slot) {
        Endpoint endpoint = endpoint(slot);
        return endpoint == null || endpoint.local >= endpoint.inventory.getSizeInventory() ? null
            : endpoint.inventory.getStackInSlot(endpoint.local);
    }

    ItemStack decrStackSize(int slot, int amount) {
        Endpoint endpoint = endpoint(slot);
        return endpoint == null || endpoint.local >= endpoint.inventory.getSizeInventory() ? null
            : endpoint.inventory.decrStackSize(endpoint.local, amount);
    }

    ItemStack getStackInSlotOnClosing(int slot) {
        Endpoint endpoint = endpoint(slot);
        return endpoint == null || endpoint.local >= endpoint.inventory.getSizeInventory() ? null
            : endpoint.inventory.getStackInSlotOnClosing(endpoint.local);
    }

    void setInventorySlotContents(int slot, ItemStack stack) {
        Endpoint endpoint = endpoint(slot);
        if (endpoint == null || endpoint.local >= endpoint.inventory.getSizeInventory()) {
            return;
        }

        endpoint.inventory.setInventorySlotContents(endpoint.local, stack);
        endpoint.inventory.markDirty();
    }

    int getInventoryStackLimit() {
        return getSizeInventory() > 0 ? 64 : 0;
    }

    boolean isItemValidForSlot(int slot, ItemStack stack) {
        Endpoint endpoint = endpoint(slot);
        return endpoint != null && endpoint.local < endpoint.inventory.getSizeInventory()
            && endpoint.inventory.isItemValidForSlot(endpoint.local, stack);
    }

    boolean canInsertItem(int slot, ItemStack stack, int side) {
        Endpoint endpoint = endpoint(slot);
        if (endpoint == null || endpoint.local >= endpoint.inventory.getSizeInventory()) {
            return false;
        }
        if (endpoint.inventory instanceof ISidedInventory) {
            return ((ISidedInventory) endpoint.inventory).canInsertItem(endpoint.local, stack, endpoint.face);
        }
        return endpoint.inventory.isItemValidForSlot(endpoint.local, stack);
    }

    boolean canExtractItem(int slot, ItemStack stack, int side) {
        Endpoint endpoint = endpoint(slot);
        if (endpoint == null || endpoint.local >= endpoint.inventory.getSizeInventory()) {
            return false;
        }
        if (endpoint.inventory instanceof ISidedInventory) {
            return ((ISidedInventory) endpoint.inventory).canExtractItem(endpoint.local, stack, endpoint.face);
        }
        return true;
    }

    private Endpoint endpoint(int slot) {
        if (slot < SLOT_BASE) {
            return null;
        }

        int encoded = slot - SLOT_BASE;
        int face = encoded / SLOTS_PER_FACE;
        int local = encoded % SLOTS_PER_FACE;
        if (face < 0 || face >= 6) {
            return null;
        }

        IInventory inventory = inventoryForFace(face);
        return inventory == null ? null : new Endpoint(inventory, face, local);
    }

    private IInventory inventoryForFace(int face) {
        return TunnelLinkResolver.getInsideInventory(machine, face);
    }

    private int encode(int face, int local) {
        return SLOT_BASE + face * SLOTS_PER_FACE + local;
    }

    private static final class Endpoint {

        private final IInventory inventory;
        private final int face;
        private final int local;

        private Endpoint(IInventory inventory, int face, int local) {
            this.inventory = inventory;
            this.face = face;
            this.local = local;
        }
    }
}
