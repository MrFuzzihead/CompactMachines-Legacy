package org.dave.CompactMachines.integration.nei;

import net.minecraft.nbt.NBTTagCompound;

import org.dave.CompactMachines.reference.Reference;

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
        { filter("machine:0"), "nei.compactmachines.machine.0" },
        { filter("machine:1"), "nei.compactmachines.machine.1" },
        { filter("machine:2"), "nei.compactmachines.machine.2" },
        { filter("machine:3"), "nei.compactmachines.machine.3" },
        { filter("machine:4"), "nei.compactmachines.machine.4" },
        { filter("machine:5"), "nei.compactmachines.machine.5" },
        // Blocks.
        { filter("interface"), "nei.compactmachines.interface" }, { filter("tunnel"), "nei.compactmachines.interface" },
        { filter("redstonetunnel"), "nei.compactmachines.redstonetunnel" },
        { filter("interfacedecor"), "nei.compactmachines.interface" },
        { filter("interfacecreative"), "nei.compactmachines.interface" },
        { filter("innerwall"), "nei.compactmachines.wall" }, { filter("innerwalldecor"), "nei.compactmachines.wall" },
        { filter("innerwallcreative"), "nei.compactmachines.wall" },
        { filter("resizingcube"), "nei.compactmachines.resizingcube" },
        // Items.
        { filter("psd"), "nei.compactmachines.psd" }, { filter("quantumentangler"), "nei.compactmachines.entangler" },
        { filter("interfaceitem"), "nei.compactmachines.interfaceitem" },
        { filter("tunneltool"), "nei.compactmachines.interfaceitem" },
        { filter("redstonetunneltool"), "nei.compactmachines.redstonetunnel" },
        { filter("shrinker"), "nei.compactmachines.atom" }, { filter("enlarger"), "nei.compactmachines.atom" } };

    private NEIInfoPages() {}

    private static String filter(String id) {
        return "<" + Reference.MOD_ID + ":" + id + ">";
    }

    public static int pageCount() {
        return PAGES.length;
    }

    public static String[] filters() {
        String[] filters = new String[PAGES.length];
        for (int i = 0; i < PAGES.length; i++) {
            filters[i] = PAGES[i][0];
        }
        return filters;
    }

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
