package org.dave.CompactMachines.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;
import net.minecraftforge.client.MinecraftForgeClient;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.client.CMConfigGUI;
import org.dave.CompactMachines.client.CMGuiFactory;
import org.dave.CompactMachines.client.gui.psd.GuiPSDScreen;
import org.dave.CompactMachines.client.render.RenderMachineItem;
import org.dave.CompactMachines.client.render.RenderPersonalShrinkingDevice;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.init.ModItems;
import org.dave.CompactMachines.integration.nei.NEIInfoPages;
import org.dave.CompactMachines.machines.world.WorldProviderMachines;
import org.dave.CompactMachines.proxy.ClientProxy;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.reference.Textures;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Client-only in-game assertions. These cover the registrations that only exist on the physical client: the sided
 * proxy, the item renderer, the config GUI factory and the resource locations used by the GUI screens.
 */
@SideOnly(Side.CLIENT)
public final class ClientGameTests {

    private ClientGameTests() {}

    public static int runAll() {
        GameTestSupport.reset();

        Minecraft minecraft = Minecraft.getMinecraft();
        GameTestSupport.check("Minecraft client instance exists", minecraft != null);
        if (minecraft != null) {
            GameTestSupport.check("client data directory exists", minecraft.mcDataDir != null);
            GameTestSupport.check("client texture manager exists", minecraft.getTextureManager() != null);
            GameTestSupport.check("client has a current screen", minecraft.currentScreen != null);
        }

        GameTestSupport.check(
            "running on the physical client",
            FMLCommonHandler.instance()
                .getSide() == Side.CLIENT);
        GameTestSupport.check("client proxy is active", CompactMachines.proxy instanceof ClientProxy);
        GameTestSupport.check(
            "client proxy reports the client side",
            CompactMachines.proxy != null && CompactMachines.proxy.isClient());

        checkItemRenderer();
        checkConfigGui();
        checkResourceLocations();
        checkClientRegistries();
        checkNeiInfoPages();
        checkWailaIntegration();
        checkTooltips();
        checkMachineNames();
        checkUpgradedMachineVisuals();
        GameTestSupport.check("PSD guide screen is available", new GuiPSDScreen() != null);

        return GameTestSupport.failures();
    }

    private static void checkItemRenderer() {
        ItemStack shrinkingDevice = new ItemStack(ModItems.psd);

        Object firstPerson = MinecraftForgeClient
            .getItemRenderer(shrinkingDevice, ItemRenderType.EQUIPPED_FIRST_PERSON);
        GameTestSupport.check("PSD item renderer is registered", firstPerson != null);
        GameTestSupport
            .check("PSD item renderer has the expected type", firstPerson instanceof RenderPersonalShrinkingDevice);
        // The renderer deliberately handles only the first-person view; a change here would affect every other view.
        GameTestSupport.check(
            "PSD item renderer leaves the inventory view alone",
            MinecraftForgeClient.getItemRenderer(shrinkingDevice, ItemRenderType.INVENTORY) == null);

        Object machineRenderer = MinecraftForgeClient
            .getItemRenderer(new ItemStack(ModBlocks.machine), ItemRenderType.INVENTORY);
        GameTestSupport
            .check("machine item has a custom inventory renderer", machineRenderer instanceof RenderMachineItem);
    }

    private static void checkConfigGui() {
        CMGuiFactory factory = new CMGuiFactory();
        GameTestSupport.check("config GUI factory is instantiable", factory != null);
        GameTestSupport
            .check("config GUI factory points at the config screen", factory.mainConfigGuiClass() == CMConfigGUI.class);
    }

    private static void checkResourceLocations() {
        GameTestSupport.check(
            "machine GUI texture path",
            "textures/gui/machine.png".equals(Textures.Gui.MACHINE.getResourcePath()));
        GameTestSupport.check(
            "interface GUI texture path",
            "textures/gui/interface.png".equals(Textures.Gui.INTERFACE.getResourcePath()));
        GameTestSupport.check(
            "villager texture path",
            "textures/entities/villager.png".equals(Textures.Entities.VILLAGER.getResourcePath()));
        // Cloud height is a client-only WorldProvider method, so the server harness cannot assert it.
        GameTestSupport
            .check("the machine dimension has no clouds", new WorldProviderMachines().getCloudHeight() == -5);
    }

    private static void checkClientRegistries() {
        // The block and item registries are loaded on both sides. Checking one on each side catches a class-loading
        // difference between the client and dedicated server harnesses.
        GameTestSupport.check("machine block is registered on the client", ModBlocks.machine != null);
        GameTestSupport.check("PSD item is registered on the client", ModItems.psd != null);
        // RenderingRegistry is a client-only registry that is populated by the proxy during init.
        GameTestSupport.check("rendering registry is initialised", RenderingRegistry.getNextAvailableRenderId() > 0);
    }

    private static void checkMachineNames() {
        String[] expected = { "Tiny Compact Machine", "Small Compact Machine", "Compact Machine",
            "Large Compact Machine", "Giant Compact Machine", "Maximum Compact Machine" };
        for (int meta = 0; meta < expected.length; meta++) {
            String name = new ItemStack(ModBlocks.machine, 1, meta).getDisplayName();
            GameTestSupport.check("machine name for metadata " + meta, expected[meta].equals(name));
        }
    }

    private static void checkUpgradedMachineVisuals() {
        ItemStack normal = new ItemStack(ModBlocks.machine, 1, 0);
        ItemStack upgraded = new ItemStack(ModBlocks.machine, 1, 0);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("upgraded", true);
        upgraded.setTagCompound(tag);

        Item item = Item.getItemFromBlock(ModBlocks.machine);
        IIcon normalIcon = item.getIconIndex(normal);
        IIcon upgradedIcon = item.getIconIndex(upgraded);
        GameTestSupport.check("normal machine icon exists", normalIcon != null);
        GameTestSupport.check("upgraded machine icon exists", upgradedIcon != null);
        GameTestSupport.check(
            "upgraded machine uses the upgraded icon",
            normalIcon != null && upgradedIcon != null
                && !normalIcon.getIconName()
                    .equals(upgradedIcon.getIconName())
                && upgradedIcon.getIconName()
                    .contains("_upg"));
        GameTestSupport.check(
            "upgraded machine tooltip is visible",
            upgraded.getTooltip(Minecraft.getMinecraft().thePlayer, false)
                .stream()
                .anyMatch(line -> line.contains("Upgraded")));
    }

    private static void checkTooltips() {
        checkTooltip(new ItemStack(ModBlocks.machine), "Use a Personal Shrinking Device to enter");
        checkTooltip(new ItemStack(ModBlocks.interfaceblock), "Side buffer and hopping control");
        checkTooltip(new ItemStack(ModBlocks.interfaceblockdecor), "Side buffer and hopping control");
        checkTooltip(new ItemStack(ModBlocks.innerwall), "Protected room wall");
        checkTooltip(new ItemStack(ModBlocks.innerwalldecor), "Protected room wall");
        checkTooltip(new ItemStack(ModBlocks.interfaceblockcreative), "Creative-only fake block");
        checkTooltip(new ItemStack(ModBlocks.resizingcube), "Crafts Compact Machines");
        checkTooltip(new ItemStack(ModItems.psd), "Enters machines; opens the guide outside");
        checkTooltip(new ItemStack(ModItems.quantumentangler), "Links upgraded machines to one room");
        checkTooltip(new ItemStack(ModItems.interfaceitem), "Crafting component for Compact Machines");
        checkTooltip(new ItemStack(ModItems.shrinker), "Crafts the World Resizing Interface");
        checkTooltip(new ItemStack(ModItems.enlarger), "Crafts the World Resizing Interface");
    }

    private static void checkTooltip(ItemStack stack, String expected) {
        boolean found = stack.getTooltip(Minecraft.getMinecraft().thePlayer, false)
            .stream()
            .anyMatch(line -> line.contains(expected));
        GameTestSupport.check("tooltip for " + stack.getDisplayName(), found);
    }

    private static void checkNeiInfoPages() {
        if (!Loader.isModLoaded("NotEnoughItems")) {
            return;
        }

        try {
            Class<?> informationHandler = Class.forName("codechicken.nei.recipe.InformationHandler");
            Field pagesField = informationHandler.getDeclaredField("ITEM_INFO");
            pagesField.setAccessible(true);
            List<?> pages = (List<?>) pagesField.get(null);
            GameTestSupport.check(
                "NEI registered every CompactMachines information page",
                pages != null && pages.size() == NEIInfoPages.pageCount());

            checkNeiFilter("<" + Reference.MOD_ID + ":machine:0>", new ItemStack(ModBlocks.machine, 1, 0), true);
            checkNeiFilter("<" + Reference.MOD_ID + ":machine:0>", new ItemStack(ModBlocks.machine, 1, 1), false);
            checkNeiFilter("<" + Reference.MOD_ID + ":psd>", new ItemStack(ModItems.psd), true);

            for (String filter : NEIInfoPages.filters()) {
                String identifier = filter.substring(filter.indexOf(':') + 1, filter.length() - 1);
                String[] parts = identifier.split(":");
                ItemStack stack = GameRegistry.findItemStack(Reference.MOD_ID, parts[0], 1);
                if (stack == null) {
                    GameTestSupport.check("NEI filter target exists: " + filter, false);
                    continue;
                }
                if (parts.length > 1) {
                    stack.setItemDamage(Integer.parseInt(parts[1]));
                }
                checkNeiFilter(filter, stack, true);
            }
        } catch (Throwable t) {
            GameTestSupport.check("NEI information pages can be inspected: " + t, false);
        }
    }

    private static void checkWailaIntegration() {
        if (!Loader.isModLoaded("Waila")) {
            return;
        }

        try {
            final List<String> registrations = new ArrayList<String>();
            Class<?> registrarClass = Class.forName("mcp.mobius.waila.api.IWailaRegistrar");
            Object registrar = Proxy.newProxyInstance(
                registrarClass.getClassLoader(),
                new Class<?>[] { registrarClass },
                (proxy, method, args) -> {
                    if (method.getName()
                        .startsWith("register") && args != null
                        && args.length >= 2) {
                        registrations.add(method.getName() + ":" + args[1]);
                    }
                    return null;
                });

            Class<?> handler = Class.forName("org.dave.CompactMachines.handler.WailaHandler");
            handler.getMethod("callbackRegister", registrarClass)
                .invoke(null, registrar);

            long interfaceBodies = registrations.stream()
                .filter(
                    entry -> entry.equals("registerBodyProvider:class org.dave.CompactMachines.block.BlockInterface"))
                .count();
            GameTestSupport.check("Waila registers one common interface body provider", interfaceBodies == 1);
            GameTestSupport.check(
                "Waila does not register duplicate normal-tunnel bodies",
                registrations.stream()
                    .noneMatch(entry -> entry.contains("BlockTunnel")));
            GameTestSupport.check(
                "Waila does not register duplicate redstone-tunnel bodies",
                registrations.stream()
                    .noneMatch(entry -> entry.contains("BlockRedstoneTunnel")));
            GameTestSupport.check(
                "Waila registers the machine NBT provider",
                registrations.contains("registerNBTProvider:class org.dave.CompactMachines.block.BlockMachine"));
        } catch (Throwable t) {
            GameTestSupport.check("Waila integration can be inspected: " + t, false);
        }
    }

    private static void checkNeiFilter(String filterText, ItemStack stack, boolean expected) throws Exception {
        Class<?> parser = Class.forName("codechicken.nei.util.ItemStackFilterParser");
        Object filter = parser.getMethod("parse", String.class)
            .invoke(null, filterText);
        Class<?> filterType = Class.forName("codechicken.nei.api.ItemFilter");
        boolean matched = Boolean.TRUE.equals(
            filterType.getMethod("matches", ItemStack.class)
                .invoke(filter, stack));
        GameTestSupport.check(
            "NEI filter " + filterText + " matches " + stack.getDisplayName() + " = " + expected,
            matched == expected);
    }
}
