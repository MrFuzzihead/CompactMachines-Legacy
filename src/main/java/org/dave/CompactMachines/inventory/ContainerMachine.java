package org.dave.CompactMachines.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;

import org.dave.CompactMachines.tileentity.TileEntityMachine;

public class ContainerMachine extends ContainerCM {

    private final TileEntityMachine tileEntityMachine;

    public ContainerMachine(InventoryPlayer inventoryPlayer, TileEntityMachine tileEntityMachine) {
        this.tileEntityMachine = tileEntityMachine;

        // The machine has no visible item buffer. Items are accessed through the tunnel proxies; the GUI only keeps
        // the player's inventory.
        for (int inventoryRowIndex = 0; inventoryRowIndex < PLAYER_INVENTORY_ROWS; ++inventoryRowIndex) {
            for (int inventoryColumnIndex = 0; inventoryColumnIndex
                < PLAYER_INVENTORY_COLUMNS; ++inventoryColumnIndex) {
                this.addSlotToContainer(
                    new Slot(
                        inventoryPlayer,
                        inventoryColumnIndex + inventoryRowIndex * 9 + 9,
                        8 + inventoryColumnIndex * 18,
                        106 + inventoryRowIndex * 18));
            }
        }

        for (int actionBarSlotIndex = 0; actionBarSlotIndex < PLAYER_INVENTORY_COLUMNS; ++actionBarSlotIndex) {
            this.addSlotToContainer(new Slot(inventoryPlayer, actionBarSlotIndex, 8 + actionBarSlotIndex * 18, 164));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player.getDistanceSq(
            tileEntityMachine.xCoord + 0.5D,
            tileEntityMachine.yCoord + 0.5D,
            tileEntityMachine.zCoord + 0.5D) <= 64.0D;
    }
}
