package org.dave.CompactMachines.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ItemBlockMachine extends ItemBlock {

    public ItemBlockMachine(Block block) {
        super(block);

        this.setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int meta) {
        return meta < 0 || meta > 5 ? 0 : meta;
    }

    @Override
    public String getItemStackDisplayName(ItemStack itemStack) {
        int meta = itemStack.getItemDamage();
        if (meta >= 0 && meta <= 5) {
            return StatCollector.translateToLocal("tile.compactmachines:machine.name." + meta);
        }
        return super.getItemStackDisplayName(itemStack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return ((org.dave.CompactMachines.block.BlockMachine) field_150939_a).getIconForItem(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack itemStack, EntityPlayer entityPlayer, List list, boolean flag) {
        int metaData = itemStack.getItemDamage();

        if (metaData == 0) {
            list.add(StatCollector.translateToLocal("tooltip.cm:machine.size.zero"));
        } else if (metaData == 1) {
            list.add(StatCollector.translateToLocal("tooltip.cm:machine.size.one"));
        } else if (metaData == 2) {
            list.add(StatCollector.translateToLocal("tooltip.cm:machine.size.two"));
        } else if (metaData == 3) {
            list.add(StatCollector.translateToLocal("tooltip.cm:machine.size.three"));
        } else if (metaData == 4) {
            list.add(StatCollector.translateToLocal("tooltip.cm:machine.size.four"));
        } else if (metaData == 5) {
            list.add(StatCollector.translateToLocal("tooltip.cm:machine.size.five"));
        }

        if (itemStack.stackTagCompound != null) {
            boolean upgraded = itemStack.stackTagCompound.getBoolean("upgraded")
                || itemStack.stackTagCompound.getInteger("coords") > -1;
            if (upgraded) {
                list.add(EnumChatFormatting.GOLD + StatCollector.translateToLocal("tooltip.cm:machine.upgraded"));
            }
            if (itemStack.stackTagCompound.hasKey("coords")) {
                int coords = itemStack.stackTagCompound.getInteger("coords");
                if (coords > -1) {
                    list.add(StatCollector.translateToLocal("tooltip.cm:machine.coords") + ": " + coords);
                }
            }
        }
    }

}
