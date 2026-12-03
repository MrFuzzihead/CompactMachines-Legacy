package org.dave.CompactMachines.utility;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

public class FluidUtils {

    public static int B = FluidContainerRegistry.BUCKET_VOLUME;
    public static FluidStack water = new FluidStack(FluidRegistry.WATER, 1000);
    public static FluidStack lava = new FluidStack(FluidRegistry.LAVA, 1000);

    public static boolean fillTankWithContainer(IFluidHandler tank, EntityPlayer player) {
        return fillTankWithContainer(tank, player, ForgeDirection.UNKNOWN);
    }

    public static boolean fillTankWithContainer(IFluidHandler tank, EntityPlayer player, ForgeDirection dir) {
        ItemStack stack = player.getCurrentEquippedItem();
        FluidStack liquid = FluidContainerRegistry.getFluidForFilledItem(stack);

        if (liquid == null) {
            return false;
        }

        if (tank.fill(dir, liquid, false) != liquid.amount) {
            return false;
        }

        tank.fill(dir, liquid, true);

        ItemHelper.consumeItem(player.inventory, player.inventory.currentItem);

        player.inventoryContainer.detectAndSendChanges();
        return true;
    }

    public static boolean emptyTankIntoContainer(IFluidHandler tank, EntityPlayer player, FluidStack tankLiquid) {
        return emptyTankIntoContainer(tank, player, tankLiquid, ForgeDirection.UNKNOWN);
    }

    public static boolean emptyTankIntoContainer(IFluidHandler tank, EntityPlayer player, FluidStack tankLiquid,
        ForgeDirection dir) {
        if (tank == null || tankLiquid == null || tankLiquid.amount <= 0) {
            return false;
        }

        ItemStack stack = player.getCurrentEquippedItem();

        if (stack == null || !FluidContainerRegistry.isEmptyContainer(stack)) {
            return false;
        }

        ItemStack filled = FluidContainerRegistry.fillFluidContainer(tankLiquid, stack);
        FluidStack liquid = FluidContainerRegistry.getFluidForFilledItem(filled);

        if (filled == null || liquid == null || liquid.amount <= 0) {
            return false;
        }

        // Drain only after we know the exact amount available, then refund if the player's inventory cannot accept
        // the filled container. The old order drained first and voided the fluid when the inventory was full.
        FluidStack drained = tank.drain(dir, liquid.amount, true);
        if (drained == null || drained.amount != liquid.amount) {
            if (drained != null && drained.amount > 0) {
                tank.fill(dir, drained, true);
            }
            return false;
        }

        if (stack.stackSize == 1) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, filled);
        } else if (player.inventory.addItemStackToInventory(filled)) {
            stack.stackSize--;
        } else {
            tank.fill(dir, drained, true);
            return false;
        }

        player.inventoryContainer.detectAndSendChanges();
        return true;
    }

    public static FluidStack copy(FluidStack liquid, int quantity) {
        liquid = liquid.copy();
        liquid.amount = quantity;
        return liquid;
    }

    public static FluidStack read(NBTTagCompound tag) {
        FluidStack stack = FluidStack.loadFluidStackFromNBT(tag);
        return stack != null && stack.getFluid() != null ? stack : new FluidStack(FluidRegistry.WATER, 0);
    }

    public static NBTTagCompound write(FluidStack fluid, NBTTagCompound tag) {
        return fluid == null || fluid.getFluid() == null ? new NBTTagCompound()
            : fluid.writeToNBT(new NBTTagCompound());
    }

    public static int getLuminosity(FluidStack stack, double density) {
        Fluid fluid = stack.getFluid();
        if (fluid == null) {
            return 0;
        }
        int light = fluid.getLuminosity(stack);
        if (fluid.isGaseous()) {
            light = (int) (light * density);
        }
        return light;
    }
}
