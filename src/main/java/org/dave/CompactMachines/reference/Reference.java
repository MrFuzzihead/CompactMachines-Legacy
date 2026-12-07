package org.dave.CompactMachines.reference;

import net.minecraft.item.Item;

import org.dave.CompactMachines.Tags;

public class Reference {

    public static final String MOD_ID = "CompactMachines";
    public static final String MOD_NAME = "Compact Machines";
    public static final String VERSION = Tags.VERSION;
    public static final String CLIENT_PROXY_CLASS = "org.dave.CompactMachines.proxy.ClientProxy";
    public static final String SERVER_PROXY_CLASS = "org.dave.CompactMachines.proxy.ServerProxy";
    public static final String GUI_FACTORY_CLASS = "org.dave.CompactMachines.client.gui.GuiFactory";
    public static final String WAILA_CALLBACK = "org.dave.CompactMachines.handler.WailaHandler.callbackRegister";

    public static boolean AE_AVAILABLE = false;
    public static boolean CC_AVAILABLE = false;
    public static boolean COFH_AVAILABLE = false;
    public static boolean IC2_AVAILABLE = false;
    public static boolean PR_AVAILABLE = false;
    public static boolean OC_AVAILABLE = false;
    public static boolean MEK_AVAILABLE = false;
    public static boolean BOTANIA_AVAILABLE = false;
    public static boolean THAUMCRAFT_AVAILABLE = false;
    public static boolean PNEUMATICCRAFT_AVAILABLE = false;

    public static Item upgradeItem = null;

    public static int getBoxSize(int type) {
        if (type <= 0) {
            return 4;
        }
        if (type == 1) {
            return 6;
        }
        if (type == 2) {
            return 8;
        }
        if (type == 3) {
            return 10;
        }
        if (type == 4) {
            return 12;
        }
        if (type >= 5) {
            return 14;
        }

        return 8;
    }
}
