package org.dave.CompactMachines.integration.nei;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInterModComms;

/**
 * Registers the mod's in-game documentation with NEI's built-in information handler. Using the IMC API keeps NEI an
 * optional client-only integration, while the pages are shown in the normal usage view when the player presses U on a
 * Compact Machines item.
 */
public final class NEIInfoPages {

    private static final String NEI_MOD_ID = "NotEnoughItems";
    private static final String ADD_ITEM_INFO = "addItemInfo";

    static final String[][] PAGES = {
        // Machine sizes use an exact metadata so each size gets its own page.
        { "<compactmachines:machine:0>", "nei.compactmachines.machine.0" },
        { "<compactmachines:machine:1>", "nei.compactmachines.machine.1" },
        { "<compactmachines:machine:2>", "nei.compactmachines.machine.2" },
        { "<compactmachines:machine:3>", "nei.compactmachines.machine.3" },
        { "<compactmachines:machine:4>", "nei.compactmachines.machine.4" },
        { "<compactmachines:machine:5>", "nei.compactmachines.machine.5" },
        // Blocks.
        { "<compactmachines:interface>", "nei.compactmachines.interface" },
        { "<compactmachines:interfacedecor>", "nei.compactmachines.interface" },
        { "<compactmachines:interfacecreative>", "nei.compactmachines.interface" },
        { "<compactmachines:innerwall>", "nei.compactmachines.wall" },
        { "<compactmachines:innerwalldecor>", "nei.compactmachines.wall" },
        { "<compactmachines:innerwallcreative>", "nei.compactmachines.wall" },
        { "<compactmachines:resizingcube>", "nei.compactmachines.resizingcube" },
        // Items.
        { "<compactmachines:psd>", "nei.compactmachines.psd" },
        { "<compactmachines:quantumentangler>", "nei.compactmachines.entangler" },
        { "<compactmachines:interfaceitem>", "nei.compactmachines.interfaceitem" },
        { "<compactmachines:shrinker>", "nei.compactmachines.atom" },
        { "<compactmachines:enlarger>", "nei.compactmachines.atom" } };

    private NEIInfoPages() {}

    public static void register() {
        if (!Loader.isModLoaded(NEI_MOD_ID)) {
            return;
        }

        for (String[] page : PAGES) {
            FMLInterModComms.sendMessage(NEI_MOD_ID, ADD_ITEM_INFO, createPageTag(page[0], page[1]));
        }
    }

    static NBTTagCompound createPageTag(String filter, String page) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("filter", filter);
        tag.setString("page", page);
        return tag;
    }
}
