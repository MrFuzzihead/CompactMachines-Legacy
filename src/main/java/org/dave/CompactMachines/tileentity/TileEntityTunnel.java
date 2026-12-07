package org.dave.CompactMachines.tileentity;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.dave.CompactMachines.integration.AbstractSharedStorage;
import org.dave.CompactMachines.integration.fluid.FluidSharedStorage;
import org.dave.CompactMachines.integration.ic2.EUSharedStorage;
import org.dave.CompactMachines.integration.ic2.EUStorageAccess;
import org.dave.CompactMachines.integration.ic2.IC2EnergyHelper;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.integration.redstoneflux.FluxSharedStorage;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;
import org.dave.CompactMachines.reference.Names;

import cofh.api.energy.IEnergyHandler;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;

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

    private IInventory getOutsideInventory() {
        return TunnelLinkResolver.getOutsideInventory(this);
    }

    private IFluidHandler getOutsideFluidHandler() {
        return TunnelLinkResolver.getOutsideFluidHandler(this);
    }

    private IEnergyHandler getOutsideEnergyHandler() {
        return TunnelLinkResolver.getOutsideEnergyHandler(this);
    }

    @Override
    protected boolean isHoppingEnabled(AbstractSharedStorage storage) {
        if (storage instanceof ItemSharedStorage || storage instanceof FluidSharedStorage) {
            return false;
        }
        if (storage instanceof FluxSharedStorage || storage instanceof EUSharedStorage) {
            return false;
        }
        return true;
    }

    @Override
    public boolean canConnectEnergy(ForgeDirection from) {
        return hasRoom();
    }

    @Override
    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        IEnergyHandler handler = getOutsideEnergyHandler();
        return handler == null ? 0 : handler.receiveEnergy(outsideAccessSide(), maxReceive, simulate);
    }

    @Override
    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        IEnergyHandler handler = getOutsideEnergyHandler();
        return handler == null ? 0 : handler.extractEnergy(outsideAccessSide(), maxExtract, simulate);
    }

    @Override
    public int getEnergyStored(ForgeDirection from) {
        IEnergyHandler handler = getOutsideEnergyHandler();
        return handler == null ? 0 : handler.getEnergyStored(outsideAccessSide());
    }

    @Override
    public int getMaxEnergyStored(ForgeDirection from) {
        IEnergyHandler handler = getOutsideEnergyHandler();
        return handler == null ? 0 : handler.getMaxEnergyStored(outsideAccessSide());
    }

    @Override
    public boolean acceptsEnergyFrom(TileEntity emitter, ForgeDirection direction) {
        IEnergySink sink = TunnelLinkResolver.getOutsideEnergySink(this);
        return sink != null ? sink.acceptsEnergyFrom(emitter, outsideAccessSide()) : hasRoom();
    }

    @Override
    public double getDemandedEnergy() {
        IEnergySink sink = TunnelLinkResolver.getOutsideEnergySink(this);
        if (sink != null) {
            return sink.getDemandedEnergy();
        }
        EUStorageAccess storage = getStorageEU();
        return storage == null ? 0.0D : Math.max(0.0D, storage.getEUCapacity() - storage.getEUStored());
    }

    @Override
    public int getSinkTier() {
        IEnergySink sink = TunnelLinkResolver.getOutsideEnergySink(this);
        return sink == null ? IC2EnergyHelper.MAX_CABLE_TIER : sink.getSinkTier();
    }

    @Override
    public double injectEnergy(ForgeDirection from, double amount, double voltage) {
        IEnergySink sink = TunnelLinkResolver.getOutsideEnergySink(this);
        if (sink != null) {
            return sink.injectEnergy(outsideAccessSide(), amount, voltage);
        }
        EUStorageAccess storage = getStorageEU();
        return storage == null ? amount : amount - storage.receiveEU(amount, false);
    }

    @Override
    public boolean emitsEnergyTo(TileEntity receiver, ForgeDirection direction) {
        IEnergySource source = TunnelLinkResolver.getOutsideEnergySource(this);
        return source != null ? source.emitsEnergyTo(receiver, outsideAccessSide()) : hasRoom();
    }

    @Override
    public double getOfferedEnergy() {
        IEnergySource source = TunnelLinkResolver.getOutsideEnergySource(this);
        if (source != null) {
            return source.getOfferedEnergy();
        }
        EUStorageAccess storage = getStorageEU();
        return storage == null ? 0.0D : storage.getEUStored();
    }

    @Override
    public void drawEnergy(double amount) {
        IEnergySource source = TunnelLinkResolver.getOutsideEnergySource(this);
        if (source != null) {
            source.drawEnergy(Math.min(amount, source.getOfferedEnergy()));
            return;
        }
        EUStorageAccess storage = getStorageEU();
        if (storage != null) {
            storage.extractEU(Math.min(amount, storage.getEUStored()), false);
        }
    }

    @Override
    public int getSourceTier() {
        IEnergySource source = TunnelLinkResolver.getOutsideEnergySource(this);
        return source == null ? IC2EnergyHelper.MAX_CABLE_TIER : source.getSourceTier();
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler == null ? 0 : handler.fill(outsideAccessSide(), resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler == null ? null : handler.drain(outsideAccessSide(), maxDrain, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler == null ? null : handler.drain(outsideAccessSide(), resource, doDrain);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler != null && handler.canDrain(outsideAccessSide(), fluid);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler != null && handler.canFill(outsideAccessSide(), fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler == null ? new FluidTankInfo[0] : handler.getTankInfo(outsideAccessSide());
    }

    @Override
    public FluidStack getFluid() {
        IFluidHandler handler = getOutsideFluidHandler();
        if (handler == null) {
            return null;
        }
        FluidTankInfo[] info = handler.getTankInfo(outsideAccessSide());
        return info == null || info.length == 0 ? null : info[0].fluid;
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
        return inventory == null ? 1 : inventory.getSizeInventory();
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
        return inventory == null ? 64 : inventory.getInventoryStackLimit();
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
        return inventory == null ? new int[] { 0 } : accessibleSlots(inventory);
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
