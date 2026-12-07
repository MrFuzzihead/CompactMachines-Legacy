package org.dave.CompactMachines;

import net.minecraft.init.Items;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.MinecraftForge;

import org.dave.CompactMachines.command.CommandMachines;
import org.dave.CompactMachines.command.CommandSetCMCoords;
import org.dave.CompactMachines.handler.CMEventHandler;
import org.dave.CompactMachines.handler.CMTickHandler;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.GuiHandler;
import org.dave.CompactMachines.handler.ServerThreadExecutor;
import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.dave.CompactMachines.handler.SharedStorageHandler.SharedStorageSaveHandler;
import org.dave.CompactMachines.handler.VillagerHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.init.ModItems;
import org.dave.CompactMachines.init.Recipes;
import org.dave.CompactMachines.machines.EntangleRegistry;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.machines.world.DimensionRegistration;
import org.dave.CompactMachines.machines.world.MachineWorldChunkloadCallback;
import org.dave.CompactMachines.network.PacketHandler;
import org.dave.CompactMachines.proxy.IProxy;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.utility.LogHelper;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.registry.GameData;
import cpw.mods.fml.relauncher.Side;

// Keep in sync with src/main/resources/mcmod.info: FML only reads this string when that file sets
// "useDependencyInformation": false, otherwise the (empty) requiredMods/dependencies lists there win.
// CoFH Core supplies the optional RF API; all CoFH-facing code is guarded by @Optional.Interface and a runtime flag.
@Mod(
    modid = Reference.MOD_ID,
    name = Reference.MOD_NAME,
    version = Reference.VERSION,
    dependencies = "after:CoFHCore;after:IC2;after:appliedenergistics2;after:ComputerCraft;after:ProjRed|Transmission;after:OpenComputers;after:Waila;after:Botania;after:LookingGlass;after:Thaumcraft;after:PneumaticCraft;after:Mekanism;",
    guiFactory = "org.dave.CompactMachines.client.CMGuiFactory")
public class CompactMachines {

    @Mod.Instance(Reference.MOD_ID)
    public static CompactMachines instance;

    @SidedProxy(clientSide = Reference.CLIENT_PROXY_CLASS, serverSide = Reference.SERVER_PROXY_CLASS)
    public static IProxy proxy;

    public MachineSaveData machineHandler;
    public EntangleRegistry entangleRegistry;

    @Mod.EventHandler
    public void preServerStart(FMLServerAboutToStartEvent event) {
        entangleRegistry.clear();
        SharedStorageHandler.reloadStorageHandler(false);

        // The dedicated server may already have registered during pre-init; integrated servers register here.
        // ensureServerDimension is idempotent and picks/persists a free id if the configured id is -1 or invalid.
        DimensionRegistration.ensureServerDimension();
    }

    @Mod.EventHandler
    public void postServerEnd(FMLServerStoppedEvent event) {
        ServerThreadExecutor.clear();
        DimensionRegistration.unregister();
    }

    @Mod.EventHandler
    public void onServerStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandSetCMCoords());
        event.registerServerCommand(new CommandMachines());
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ConfigurationHandler.init(event.getSuggestedConfigurationFile());
        FMLCommonHandler.instance()
            .bus()
            .register(new ConfigurationHandler());

        Reference.COFH_AVAILABLE = Loader.isModLoaded("CoFHCore");
        Reference.IC2_AVAILABLE = Loader.isModLoaded("IC2");
        Reference.AE_AVAILABLE = Loader.isModLoaded("appliedenergistics2");
        Reference.CC_AVAILABLE = Loader.isModLoaded("ComputerCraft");
        Reference.PR_AVAILABLE = Loader.isModLoaded("ProjRed|Transmission");
        Reference.OC_AVAILABLE = Loader.isModLoaded("OpenComputers");
        Reference.BOTANIA_AVAILABLE = Loader.isModLoaded("Botania");
        Reference.MEK_AVAILABLE = Loader.isModLoaded("Mekanism");
        Reference.THAUMCRAFT_AVAILABLE = Loader.isModLoaded("Thaumcraft");
        Reference.PNEUMATICCRAFT_AVAILABLE = Loader.isModLoaded("PneumaticCraft");

        // A dedicated server registers in pre-init so other mods can see the dimension during late loading. An
        // integrated server cannot register here because this is the physical client; preServerStart handles it.
        if (event.getSide() == Side.SERVER) {
            DimensionRegistration.ensureServerDimension();
        }

        ModItems.init();
        ModBlocks.init();
        if (ConfigurationHandler.enableVillager) {
            VillagerHandler.instance()
                .init();
        }

        CMEventHandler rte = new CMEventHandler();
        MinecraftForge.EVENT_BUS.register(rte);
        FMLCommonHandler.instance()
            .bus()
            .register(rte);

        CMTickHandler cth = new CMTickHandler();
        MinecraftForge.EVENT_BUS.register(cth);
        FMLCommonHandler.instance()
            .bus()
            .register(cth);

        MinecraftForge.EVENT_BUS.register(new SharedStorageSaveHandler());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        PacketHandler.init();
        entangleRegistry = new EntangleRegistry();

        NetworkRegistry.INSTANCE.registerGuiHandler(instance, new GuiHandler());

        if (Loader.isModLoaded("LookingGlass")) {
            FMLInterModComms.sendMessage(
                "LookingGlass",
                "API",
                "org.dave.CompactMachines.thirdparty.lookingglass.LookingGlassIntegration.register");
        } else {
            proxy.registerRenderers();
        }

        proxy.registerTileEntities();
        proxy.registerHandlers();
        if (ConfigurationHandler.enableVillager) {
            proxy.registerVillagerSkins();
        }

        Recipes.init();

        if (Loader.isModLoaded("Waila")) {
            FMLInterModComms.sendMessage("Waila", "register", Reference.WAILA_CALLBACK);
        }
        if (Reference.CC_AVAILABLE) {
            try {
                Class.forName("org.dave.CompactMachines.integration.computercraft.ComputerCraftIntegration")
                    .getMethod("register")
                    .invoke(null);
            } catch (ReflectiveOperationException e) {
                LogHelper.error("Could not register the ComputerCraft peripheral provider: " + e);
            }
        }
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        Reference.upgradeItem = GameData.getItemRegistry()
            .getObject(ConfigurationHandler.upgradeItem);
        if (Reference.upgradeItem == null) {
            LogHelper.warn("Upgrade item '" + ConfigurationHandler.upgradeItem + "' not found! Using nether_star.");
            Reference.upgradeItem = Items.nether_star;
        }
        ForgeChunkManager.setForcedChunkLoadingCallback(instance, new MachineWorldChunkloadCallback());
    }
}
