package org.dave.CompactMachines.tileentity;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.integration.AbstractSharedStorage;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.utility.WorldCoords;

/**
 * A wall port. Item access is proxied directly to the inventory adjacent to the matching face of the entangled
 * machine; the legacy shared item buffer is no longer part of this path.
 */
public class TileEntityTunnel extends TileEntityInterface implements ISidedInventory {

    private String originalBlockName;
    private int originalBlockMeta;

    public void setOriginalBlock(Block block, int meta) {
        originalBlockName = block == null ? null : Block.blockRegistry.getNameForObject(block);
        originalBlockMeta = meta;
    }

    public Block getOriginalBlock() {
        return originalBlockName == null ? null : Block.getBlockFromName(originalBlockName);
    }

    public int getOriginalBlockMeta() {
        return originalBlockMeta;
    }

    /**
     * Resolves the inventory in the overworld that this room-facing tunnel connects to. The tunnel's inside face is
     * the room side; its outside face is the matching face of the entangled machine block.
     */
    private IInventory getOutsideInventory() {
        TileEntityMachine machine = findMachine();
        if (machine == null || side < 0 || side >= 6 || machine.getWorldObj() == null) {
            return null;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(side);
        TileEntity outside = machine.getWorldObj()
            .getTileEntity(
                machine.xCoord + direction.offsetX,
                machine.yCoord + direction.offsetY,
                machine.zCoord + direction.offsetZ);
        return outside instanceof IInventory ? (IInventory) outside : null;
    }

    private TileEntityMachine findMachine() {
        if (CompactMachines.instance == null || CompactMachines.instance.entangleRegistry == null || coords < 0) {
            return null;
        }

        Map<Integer, WorldCoords> machines = CompactMachines.instance.entangleRegistry.getMachinesForCoord(coords);
        if (machines == null || machines.isEmpty()) {
            return null;
        }

        // Multiple entangled machines can share one room. Use the lowest instance id deterministically until the
        // one-machine-per-room restriction is implemented.
        Map.Entry<Integer, WorldCoords> selected = null;
        for (Map.Entry<Integer, WorldCoords> entry : machines.entrySet()) {
            if (selected == null || entry.getKey() < selected.getKey()) {
                selected = entry;
            }
        }
        if (selected == null) {
            return null;
        }

        WorldCoords position = selected.getValue();
        World world = position.getWorld();
        if (world == null) {
            return null;
        }

        TileEntity tile = world.getTileEntity(position.x, position.y, position.z);
        return tile instanceof TileEntityMachine ? (TileEntityMachine) tile : null;
    }

    @Override
    protected boolean isHoppingEnabled(AbstractSharedStorage storage) {
        return !(storage instanceof ItemSharedStorage);
    }

    private ForgeDirection outsideAccessSide() {
        return ForgeDirection.getOrientation(side)
            .getOpposite();
    }

    private int[] accessibleSlots(IInventory inventory) {
        if (inventory instanceof ISidedInventory) {
            int[] slots = ((ISidedInventory) inventory).getAccessibleSlotsFromSide(outsideAccessSide().ordinal());
            return slots == null ? new int[0] : slots;
        }

        int[] slots = new int[inventory.getSizeInventory()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public int getSizeInventory() {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? 0 : inventory.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? null : inventory.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? null : inventory.decrStackSize(slot, amount);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? null : inventory.getStackInSlotOnClosing(slot);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        IInventory inventory = getOutsideInventory();
        if (inventory == null) {
            return;
        }

        inventory.setInventorySlotContents(slot, stack);
        inventory.markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? 0 : inventory.getInventoryStackLimit();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return false;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        IInventory inventory = getOutsideInventory();
        return inventory != null && inventory.isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        IInventory inventory = getOutsideInventory();
        if (inventory == null) {
            return false;
        }
        if (inventory instanceof ISidedInventory) {
            return ((ISidedInventory) inventory).canInsertItem(slot, stack, outsideAccessSide().ordinal());
        }
        return inventory.isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        IInventory inventory = getOutsideInventory();
        if (inventory == null) {
            return false;
        }
        if (inventory instanceof ISidedInventory) {
            return ((ISidedInventory) inventory).canExtractItem(slot, stack, outsideAccessSide().ordinal());
        }
        return true;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? new int[0] : accessibleSlots(inventory);
    }

    @Override
    public String getInventoryName() {
        return hasCustomName() ? getCustomName() : Names.Containers.TUNNEL;
    }

    @Override
    public boolean hasCustomInventoryName() {
        return hasCustomName();
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        originalBlockName = tag.hasKey("originalBlock") ? tag.getString("originalBlock") : null;
        originalBlockMeta = tag.getInteger("originalBlockMeta");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (originalBlockName != null) {
            tag.setString("originalBlock", originalBlockName);
            tag.setInteger("originalBlockMeta", originalBlockMeta);
        }
    }
}
