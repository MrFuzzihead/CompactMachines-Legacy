package org.dave.CompactMachines.gametest;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.command.ICommand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.api.CompactMachinesAPI;
import org.dave.CompactMachines.api.IRemoteBlockProvider;
import org.dave.CompactMachines.block.BlockMachine;
import org.dave.CompactMachines.block.BlockProtected;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.init.ModItems;
import org.dave.CompactMachines.init.Recipes;
import org.dave.CompactMachines.integration.ic2.IC2EnergyHelper;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.item.ItemBlockMachine;
import org.dave.CompactMachines.item.ItemRedstoneTunnelTool;
import org.dave.CompactMachines.item.ItemTunnelTool;
import org.dave.CompactMachines.machines.EntangleRegistry;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.machines.tools.ChunkLoadingTools;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.machines.world.WorldProviderMachines;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityInterface;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityRedstoneTunnel;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;
import org.dave.CompactMachines.utility.WorldUtils;

import com.mojang.authlib.GameProfile;

import cofh.api.energy.IEnergyHandler;
import cofh.api.transport.IItemDuct;
import cpw.mods.fml.common.registry.GameData;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;

/**
 * In-game server assertions. Everything here needs the real game: block and item registries, a live world, and the
 * generated machine dimension. Pure logic is covered by the JUnit suite in {@code src/test/java}.
 */
public final class ServerGameTests {

    private static final int MACHINE_META = 2;
    private static final int MACHINE_X = 0;
    private static final int MACHINE_Y = 200;
    private static final int MACHINE_Z = 0;

    private static WorldServer machineWorld;
    private static int machineCoords = -1;

    private ServerGameTests() {}

    /**
     * Runs every assertion.
     *
     * @return the number of failed assertions
     */
    public static int runAll() {
        GameTestSupport.reset();

        checkRegistries();
        checkConfiguration();
        checkMachineTileEntity();
        checkCubeGeneration();
        checkPublicApi();
        checkSpawnLocation();
        checkMachineSaveData();
        checkEntangleRegistry();
        checkChunkLoading();
        checkMachineRemoval();

        checkRecipes();
        checkCommand();
        checkBiome();
        checkItemDuctBridge();

        return GameTestSupport.failures();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Registries
    // ---------------------------------------------------------------------------------------------------------

    private static void checkRegistries() {
        Block[] blocks = { ModBlocks.machine, ModBlocks.interfaceblock, ModBlocks.interfaceblockdecor,
            ModBlocks.interfaceblockcreative, ModBlocks.innerwall, ModBlocks.innerwalldecor,
            ModBlocks.innerwallcreative, ModBlocks.resizingcube, ModBlocks.tunnel, ModBlocks.redstonetunnel };
        for (Block block : blocks) {
            String name = block == null ? null
                : GameData.getBlockRegistry()
                    .getNameForObject(block);
            GameTestSupport.check(
                "block registered: " + name,
                name != null && name.toLowerCase()
                    .startsWith(Reference.MOD_ID.toLowerCase() + ":"));
        }

        Item[] items = { ModItems.psd, ModItems.shrinker, ModItems.enlarger, ModItems.interfaceitem,
            ModItems.quantumentangler, ModItems.tunneltool, ModItems.redstonetunneltool };
        for (Item item : items) {
            String name = item == null ? null
                : GameData.getItemRegistry()
                    .getNameForObject(item);
            GameTestSupport.check(
                "item registered: " + name,
                name != null && name.toLowerCase()
                    .startsWith(Reference.MOD_ID.toLowerCase() + ":"));
        }

        GameTestSupport.check("machine block is a BlockMachine", ModBlocks.machine instanceof BlockMachine);
        GameTestSupport.check(
            "machine item has the expected metadata",
            new ItemStack(ModBlocks.machine, 1, 4).getItemDamage() == 4);
        GameTestSupport.check(
            "machine item is an ItemBlockMachine",
            Item.getItemFromBlock(ModBlocks.machine) instanceof ItemBlockMachine);
        GameTestSupport.check("the core machine wall is protected", ModBlocks.innerwall instanceof BlockProtected);
        GameTestSupport
            .check("the decorative machine wall is breakable", !(ModBlocks.innerwalldecor instanceof BlockProtected));
        GameTestSupport
            .check("the creative machine wall is protected", ModBlocks.innerwallcreative instanceof BlockProtected);
        GameTestSupport
            .check("the decorative wall uses the room light opacity", ModBlocks.innerwalldecor.getLightOpacity() == 1);
    }

    // ---------------------------------------------------------------------------------------------------------
    // Configuration and the machine dimension
    // ---------------------------------------------------------------------------------------------------------

    private static void checkConfiguration() {
        GameTestSupport.check("a machine dimension id was assigned", ConfigurationHandler.dimensionId != -1);
        GameTestSupport
            .check("the cube distance is a sane multiple of a chunk", ConfigurationHandler.cubeDistance >= 16);
        GameTestSupport.check("the upgrade item is available", Reference.upgradeItem != null);

        machineWorld = DimensionManager.getWorld(ConfigurationHandler.dimensionId);
        GameTestSupport.check("the machine dimension is loaded", machineWorld != null);
        if (machineWorld == null) {
            return;
        }

        GameTestSupport.check(
            "the machine dimension uses the Compact Machines provider",
            machineWorld.provider instanceof WorldProviderMachines);
        GameTestSupport.check(
            "the machine dimension has the expected name",
            "CompactMachinesWorld".equals(machineWorld.provider.getDimensionName()));
        GameTestSupport.check(
            "the respawn flag is reflected by the provider",
            machineWorld.provider.isSurfaceWorld() == ConfigurationHandler.allowRespawning);
        GameTestSupport.check("the machine handler is loaded", CompactMachines.instance.machineHandler != null);
        GameTestSupport.check(
            "the machine handler points at the machine world",
            CompactMachines.instance.machineHandler != null
                && CompactMachines.instance.machineHandler.getWorld() == machineWorld);
    }

    // ---------------------------------------------------------------------------------------------------------
    // The machine block, its tile entity and the generated cube
    // ---------------------------------------------------------------------------------------------------------

    private static void checkMachineTileEntity() {
        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        GameTestSupport.check("the overworld is loaded", overworld != null);
        if (overworld == null || CompactMachines.instance.machineHandler == null) {
            return;
        }

        boolean placed = overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z, ModBlocks.machine, MACHINE_META, 3);
        GameTestSupport.check("a machine block can be placed", placed);

        TileEntity tile = overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z);
        GameTestSupport.check("the machine block creates a tile entity", tile instanceof TileEntityMachine);
        if (!(tile instanceof TileEntityMachine)) {
            return;
        }

        TileEntityMachine machine = (TileEntityMachine) tile;
        GameTestSupport.check("the tile entity keeps its metadata", machine.meta == MACHINE_META);
        GameTestSupport.check("a new machine starts without a room", machine.coords == -1);

        try {
            int coords = CompactMachines.instance.machineHandler.createOrGetChunk(machine);
            machineCoords = coords;
            GameTestSupport.check("a room coordinate is allocated", coords >= 0);
            GameTestSupport.check("the machine stores its room coordinate", machine.coords == coords);
            GameTestSupport.check(
                "the room size is recorded",
                CompactMachines.instance.machineHandler.hasRoomSize(coords)
                    && CompactMachines.instance.machineHandler.getRoomSize(coords) == MACHINE_META);
            machine.initialize();
            GameTestSupport.check("the machine initializes without optional integrations", true);

            boolean originalPickup = ConfigurationHandler.allowPickupEmptyMachines;
            try {
                machine.isUpgraded = false;
                ConfigurationHandler.allowPickupEmptyMachines = true;
                GameTestSupport
                    .check("empty pickup drops a stackable item", machine.getItemDrop().stackTagCompound == null);
                ConfigurationHandler.allowPickupEmptyMachines = false;
                ItemStack taggedDrop = machine.getItemDrop();
                GameTestSupport.check(
                    "disabled empty pickup retains a coords tag",
                    taggedDrop.stackTagCompound != null && taggedDrop.stackTagCompound.getInteger("coords") == -1);
            } finally {
                ConfigurationHandler.allowPickupEmptyMachines = originalPickup;
            }

            boolean originalUpgraded = machine.isUpgraded;
            int originalCoords = machine.coords;
            try {
                machine.isUpgraded = true;
                machine.coords = -1;
                ItemStack upgradedDrop = machine.getItemDrop();
                GameTestSupport.check(
                    "an upgraded unused machine keeps its upgraded flag",
                    upgradedDrop.stackTagCompound != null && upgradedDrop.stackTagCompound.getBoolean("upgraded"));
            } finally {
                machine.isUpgraded = originalUpgraded;
                machine.coords = originalCoords;
            }
        } catch (Throwable t) {
            GameTestSupport.check("creating a room does not throw: " + t, false);
        }
    }

    private static void checkCubeGeneration() {
        if (machineWorld == null || machineCoords < 0) {
            GameTestSupport.check("a room is available for the cube checks", false);
            return;
        }

        GameTestSupport.check(
            "the generated cube has the expected metadata",
            CubeTools.getCubeSize(machineWorld, machineCoords) == MACHINE_META);

        int baseX = machineCoords * ConfigurationHandler.cubeDistance;
        int size = Reference.getBoxSize(MACHINE_META);

        GameTestSupport
            .check("the cube wall is an inner wall", machineWorld.getBlock(baseX + 1, 41, 0) == ModBlocks.innerwall);
        GameTestSupport.check("the cube interior is air", machineWorld.isAirBlock(baseX + 1, 41, 1));

        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            Vec3 position = CubeTools.getInterfacePosition(machineCoords, MACHINE_META, direction);
            int x = (int) position.xCoord;
            int y = (int) position.yCoord;
            int z = (int) position.zCoord;

            GameTestSupport.check(
                "the " + direction + " face is a plain wall",
                machineWorld.getBlock(x, y, z) == ModBlocks.innerwall);
            GameTestSupport.check(
                "the " + direction + " face has no preset interface tile entity",
                !(machineWorld.getTileEntity(x, y, z) instanceof TileEntityInterface));
        }

        Vec3 legacyPos = CubeTools.getInterfacePosition(machineCoords, MACHINE_META, ForgeDirection.UP);
        int legacyX = (int) legacyPos.xCoord;
        int legacyY = (int) legacyPos.yCoord;
        int legacyZ = (int) legacyPos.zCoord;
        machineWorld.setBlock(legacyX, legacyY, legacyZ, ModBlocks.interfaceblock, 0, 3);
        TileEntity legacy = machineWorld.getTileEntity(legacyX, legacyY, legacyZ);
        if (legacy instanceof TileEntityInterface) {
            TileEntityInterface legacyInterface = (TileEntityInterface) legacy;
            legacyInterface.setCoordSide(machineCoords, ForgeDirection.UP.ordinal());
            legacyInterface.setInventorySlotContents(0, new ItemStack(Items.apple, 1));
        }

        TileEntity machineTile = MinecraftServer.getServer()
            .worldServerForDimension(0)
            .getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z);
        if (machineTile instanceof TileEntityMachine) {
            CompactMachines.instance.machineHandler.createOrGetChunk((TileEntityMachine) machineTile);
        }
        GameTestSupport.check(
            "legacy preset interfaces are removed from existing rooms",
            machineWorld.getBlock(legacyX, legacyY, legacyZ) == ModBlocks.innerwall);
        GameTestSupport.check(
            "the removed preset interface tile entity is gone",
            !(machineWorld.getTileEntity(legacyX, legacyY, legacyZ) instanceof TileEntityInterface));

        checkManualWallTunnel();
        checkRedstoneTunnel();

        // The inside of the cube is one block narrower than the wall-to-wall bounding box.
        GameTestSupport.check(
            "the interface is on the cube boundary",
            CubeTools.getBoundingBoxForCube(machineCoords, size)
                .isVecInside(CubeTools.getInterfacePosition(machineCoords, MACHINE_META, ForgeDirection.UP)));
    }

    private static void checkManualWallTunnel() {
        int baseX = machineCoords * ConfigurationHandler.cubeDistance;
        int x = baseX + 1;
        int y = 41;
        int z = 0;

        GameTestSupport.check(
            "the north wall is available for the tunnel check",
            machineWorld.getBlock(x, y, z) == ModBlocks.innerwall);
        boolean converted = new ItemTunnelTool()
            .onItemUse(new ItemStack(ModItems.tunneltool), null, machineWorld, x, y, z, 0, 0.5F, 0.5F, 0.5F);
        GameTestSupport.check("the tunnel tool converts an inner wall", converted);
        GameTestSupport
            .check("the converted wall block is a tunnel", machineWorld.getBlock(x, y, z) == ModBlocks.tunnel);

        TileEntity tile = machineWorld.getTileEntity(x, y, z);
        GameTestSupport.check("the wall tunnel tile entity is present", tile instanceof TileEntityTunnel);
        if (!(tile instanceof TileEntityTunnel)) {
            return;
        }

        TileEntityTunnel tunnel = (TileEntityTunnel) tile;
        GameTestSupport.check("the wall tunnel keeps the room", tunnel.coords == machineCoords);
        GameTestSupport.check("the wall tunnel keeps the north side", tunnel.side == ForgeDirection.NORTH.ordinal());
        GameTestSupport.check(
            "the wall tunnel is mapped to its room face",
            CompactMachines.instance.machineHandler.getTunnel(machineCoords, ForgeDirection.NORTH.ordinal()) != null);

        boolean duplicate = new ItemTunnelTool()
            .onItemUse(new ItemStack(ModItems.tunneltool), null, machineWorld, x, y, z, 0, 0.5F, 0.5F, 0.5F);
        GameTestSupport.check("a second tunnel on the same face is rejected", !duplicate);

        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        Block tdItemDuctBlock = (Block) GameData.getBlockRegistry()
            .getObject("ThermalDynamics:ThermalDynamics_32");
        checkThermalDynamicsConnection(
            overworld,
            MACHINE_X,
            MACHINE_Y,
            MACHINE_Z - 1,
            ForgeDirection.SOUTH,
            "outside machine",
            tdItemDuctBlock);
        TestInventory outside = new TestInventory(2);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, outside);
        GameTestSupport.check(
            "the test outside inventory is attached",
            overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1) == outside);
        GameTestSupport.check(
            "the test machine is registered with the room",
            CompactMachines.instance.entangleRegistry.getMachinesForCoord(machineCoords) != null);

        GameTestSupport.check(
            "the tunnel exposes the outside inventory size",
            tunnel.getSizeInventory() == outside.getSizeInventory());
        GameTestSupport.check(
            "the tunnel exposes the outside inventory slots",
            tunnel.getAccessibleSlotsFromSide(ForgeDirection.SOUTH.ordinal()).length == 2);
        tile.markDirty();

        ItemStack inserted = new ItemStack(Items.apple, 3);
        tunnel.setInventorySlotContents(0, inserted);
        GameTestSupport.check(
            "items inserted into the tunnel appear in the outside inventory",
            outside.getStackInSlot(0) == inserted);
        GameTestSupport.check(
            "the tunnel does not retain a duplicate item buffer",
            tunnel.getStorageItem()
                .getStackInSlot(0) == null);

        outside.setInventorySlotContents(1, new ItemStack(Items.apple, 2));
        ItemStack extracted = tunnel.decrStackSize(1, 1);
        GameTestSupport.check(
            "items extracted through the tunnel come from the outside inventory",
            extracted != null && extracted.stackSize == 1);
        GameTestSupport.check(
            "extraction updates the outside inventory",
            outside.getStackInSlot(1) != null && outside.getStackInSlot(1).stackSize == 1);

        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
        GameTestSupport.check(
            "a tunnel with no outside inventory keeps one discoverable empty slot",
            tunnel.getSizeInventory() == 1 && tunnel.getStackInSlot(0) == null
                && tunnel.getAccessibleSlotsFromSide(ForgeDirection.SOUTH.ordinal()).length == 1);

        checkThermalDynamicsConnection(
            machineWorld,
            x,
            y,
            z + 1,
            ForgeDirection.NORTH,
            "inside tunnel",
            tdItemDuctBlock);

        TestItemDuct outsideDuct = new TestItemDuct();
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, outsideDuct);
        tunnel.setInventorySlotContents(0, new ItemStack(Items.apple, 5));
        GameTestSupport.check(
            "items inserted into the tunnel are accepted by an outside item duct",
            outsideDuct.inserted == 5 && outsideDuct.lastFrom == ForgeDirection.SOUTH);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);

        if (tunnel.getStorageFluid() != null) {
            tunnel.getStorageFluid()
                .drain(ForgeDirection.UNKNOWN, Integer.MAX_VALUE, true);
        }
        TestFluidHandler outsideFluid = new TestFluidHandler(4000);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, outsideFluid);
        FluidStack water = new FluidStack(FluidRegistry.WATER, 1000);
        int fluidFilled = tunnel.fill(ForgeDirection.SOUTH, water, true);
        GameTestSupport.check(
            "fluid inserted into the tunnel reaches the outside tank",
            fluidFilled == 1000 && outsideFluid.tank.getFluidAmount() == 1000);
        GameTestSupport.check(
            "the tunnel does not retain a duplicate fluid buffer",
            tunnel.getStorageFluid()
                .getFluid() == null
                || tunnel.getStorageFluid()
                    .getFluid().amount == 0);
        FluidStack fluidDrained = tunnel.drain(ForgeDirection.SOUTH, 400, true);
        GameTestSupport.check(
            "fluid drained through the tunnel comes from the outside tank",
            fluidDrained != null && fluidDrained.amount == 400 && outsideFluid.tank.getFluidAmount() == 600);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);

        TestInventory inside = new TestInventory(2);
        machineWorld.setBlock(x, y, z + 1, ModBlocks.tunnel, 0, 3);
        machineWorld.setTileEntity(x, y, z + 1, inside);
        CompactMachines.instance.machineHandler.removeTunnel(machineCoords, ForgeDirection.NORTH.ordinal());

        TileEntity machineTile = overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z);
        GameTestSupport
            .check("the machine tile is available for item proxying", machineTile instanceof TileEntityMachine);
        if (machineTile instanceof TileEntityMachine) {
            TileEntityMachine machineEntity = (TileEntityMachine) machineTile;
            int[] machineSlots = machineEntity.getAccessibleSlotsFromSide(ForgeDirection.NORTH.ordinal());
            GameTestSupport.check(
                "the machine backfills an existing tunnel link and exposes its inside slots",
                machineSlots.length == 2);
            GameTestSupport.check(
                "the existing tunnel link is repaired after the backfill",
                CompactMachines.instance.machineHandler.getTunnel(machineCoords, ForgeDirection.NORTH.ordinal())
                    != null);

            if (machineSlots.length == 2) {
                machineEntity.setInventorySlotContents(machineSlots[0], new ItemStack(Items.apple, 4));
                GameTestSupport.check(
                    "items inserted into the machine face reach the inside inventory",
                    inside.getStackInSlot(0) != null && inside.getStackInSlot(0).stackSize == 4);
                GameTestSupport.check(
                    "the machine does not retain a duplicate item buffer",
                    machineEntity.getStorage(ForgeDirection.NORTH.ordinal())
                        .getStackInSlot(0) == null);

                inside.setInventorySlotContents(1, new ItemStack(Items.apple, 2));
                ItemStack machineExtracted = machineEntity.decrStackSize(machineSlots[1], 1);
                GameTestSupport.check(
                    "items extracted through the machine face come from the inside inventory",
                    machineExtracted != null && machineExtracted.stackSize == 1
                        && inside.getStackInSlot(1) != null
                        && inside.getStackInSlot(1).stackSize == 1);
            }
        }
        machineWorld.setBlockToAir(x, y, z + 1);

        TestFluidHandler insideFluid = new TestFluidHandler(4000);
        machineWorld.setBlock(x, y, z + 1, ModBlocks.tunnel, 0, 3);
        machineWorld.setTileEntity(x, y, z + 1, insideFluid);
        if (machineTile instanceof TileEntityMachine) {
            TileEntityMachine machineEntity = (TileEntityMachine) machineTile;
            if (machineEntity.getStorageFluid(ForgeDirection.NORTH.ordinal()) != null) {
                machineEntity.getStorageFluid(ForgeDirection.NORTH.ordinal())
                    .drain(ForgeDirection.UNKNOWN, Integer.MAX_VALUE, true);
            }
            int machineFilled = machineEntity.fill(ForgeDirection.NORTH, water, true);
            GameTestSupport.check(
                "fluid inserted into the machine face reaches the inside tank",
                machineFilled == 1000 && insideFluid.tank.getFluidAmount() == 1000);
            GameTestSupport.check(
                "the machine does not retain a duplicate fluid buffer",
                machineEntity.getStorageFluid(ForgeDirection.NORTH.ordinal())
                    .getFluid() == null
                    || machineEntity.getStorageFluid(ForgeDirection.NORTH.ordinal())
                        .getFluid().amount == 0);
            FluidStack machineDrained = machineEntity.drain(ForgeDirection.NORTH, 250, true);
            GameTestSupport.check(
                "fluid drained through the machine face comes from the inside tank",
                machineDrained != null && machineDrained.amount == 250 && insideFluid.tank.getFluidAmount() == 750);
        }
        machineWorld.setBlockToAir(x, y, z + 1);

        if (tunnel.getStorageFlux() != null) {
            tunnel.getStorageFlux()
                .extractEnergy(Integer.MAX_VALUE, false);
        }
        TestEnergyHandler outsideEnergy = new TestEnergyHandler(2000);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, outsideEnergy);
        GameTestSupport
            .check("the tunnel reports a direct RF connection", tunnel.canConnectEnergy(ForgeDirection.SOUTH));
        int rfFilled = tunnel.receiveEnergy(ForgeDirection.SOUTH, 400, false);
        GameTestSupport.check(
            "RF inserted into the tunnel reaches the outside energy handler",
            rfFilled == 400 && outsideEnergy.stored == 400);
        int rfExtracted = tunnel.extractEnergy(ForgeDirection.SOUTH, 150, false);
        GameTestSupport.check(
            "RF extracted through the tunnel comes from the outside handler",
            rfExtracted == 150 && outsideEnergy.stored == 250);
        GameTestSupport.check(
            "the tunnel does not retain a duplicate RF buffer",
            tunnel.getStorageFlux()
                .getEnergyStored() == 0);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
        GameTestSupport.check(
            "a tunnel with no RF endpoint reports no stored energy",
            tunnel.receiveEnergy(ForgeDirection.SOUTH, 100, false) == 0
                && tunnel.getEnergyStored(ForgeDirection.SOUTH) == 0);
        GameTestSupport.check(
            "a tunnel remains discoverable before its RF endpoint exists",
            tunnel.canConnectEnergy(ForgeDirection.SOUTH));

        if (machineTile instanceof TileEntityMachine) {
            GameTestSupport.check(
                "the machine remains discoverable before its inside RF endpoint exists",
                ((TileEntityMachine) machineTile).canConnectEnergy(ForgeDirection.NORTH));
        }

        TestEnergyHandler insideEnergy = new TestEnergyHandler(2000);
        machineWorld.setBlock(x, y, z + 1, ModBlocks.tunnel, 0, 3);
        machineWorld.setTileEntity(x, y, z + 1, insideEnergy);
        if (machineTile instanceof TileEntityMachine) {
            TileEntityMachine machineEntity = (TileEntityMachine) machineTile;
            if (machineEntity.getStorageFlux(ForgeDirection.NORTH.ordinal()) != null) {
                machineEntity.getStorageFlux(ForgeDirection.NORTH.ordinal())
                    .extractEnergy(Integer.MAX_VALUE, false);
            }
            int machineRfFilled = machineEntity.receiveEnergy(ForgeDirection.NORTH, 300, false);
            GameTestSupport.check(
                "RF inserted into the machine face reaches the inside energy handler",
                machineRfFilled == 300 && insideEnergy.stored == 300);
            int machineRfExtracted = machineEntity.extractEnergy(ForgeDirection.NORTH, 100, false);
            GameTestSupport.check(
                "RF extracted through the machine face comes from the inside handler",
                machineRfExtracted == 100 && insideEnergy.stored == 200);
            GameTestSupport.check(
                "the machine does not retain a duplicate RF buffer",
                machineEntity.getStorageFlux(ForgeDirection.NORTH.ordinal())
                    .getEnergyStored() == 0);
        }
        machineWorld.setBlockToAir(x, y, z + 1);

        TestItemDuct insideDuct = new TestItemDuct();
        machineWorld.setBlock(x, y, z + 1, ModBlocks.tunnel, 0, 3);
        machineWorld.setTileEntity(x, y, z + 1, insideDuct);
        if (machineTile instanceof TileEntityMachine) {
            TileEntityMachine machineEntity = (TileEntityMachine) machineTile;
            int[] machineSlots = machineEntity.getAccessibleSlotsFromSide(ForgeDirection.NORTH.ordinal());
            if (machineSlots.length > 0) {
                machineEntity.setInventorySlotContents(machineSlots[0], new ItemStack(Items.apple, 6));
            }
            GameTestSupport.check(
                "items inserted into the machine face are accepted by an inside item duct",
                insideDuct.inserted == 6 && insideDuct.lastFrom == ForgeDirection.NORTH);
        }
        machineWorld.setBlockToAir(x, y, z + 1);

        checkIC2Energy(tunnel);

        EntityPlayerMP player = new EntityPlayerMP(
            MinecraftServer.getServer(),
            machineWorld,
            new GameProfile(UUID.randomUUID(), "cm-gametest-tunnel"),
            new ItemInWorldManager(machineWorld));
        player.dimension = ConfigurationHandler.dimensionId;
        player.setPosition(x + 0.5D, y, z + 1.5D);

        // Simulate a legacy tunnel whose tile entity was lost. Removal must still work from the tunnel block alone.
        machineWorld.removeTileEntity(x, y, z);
        player.setSneaking(true);
        boolean removed = new ItemTunnelTool()
            .onItemUse(new ItemStack(ModItems.tunneltool), player, machineWorld, x, y, z, 0, 0.5F, 0.5F, 0.5F);
        GameTestSupport.check("sneak-right-click removes a tile-less legacy tunnel", removed);
        GameTestSupport.check(
            "the removed wall tunnel restores the inner wall",
            machineWorld.getBlock(x, y, z) == ModBlocks.innerwall);
        GameTestSupport.check(
            "removing a wall tunnel clears its room-face link",
            CompactMachines.instance.machineHandler.getTunnel(machineCoords, ForgeDirection.NORTH.ordinal()) == null);
    }

    private static void checkPublicApi() {
        if (machineCoords < 0) {
            GameTestSupport.check("a room is available for the API checks", false);
            return;
        }

        int size = Reference.getBoxSize(MACHINE_META);
        int baseX = machineCoords * ConfigurationHandler.cubeDistance;
        GameTestSupport.check("the public API sees the room", CompactMachinesAPI.roomExists(machineCoords));
        GameTestSupport.check(
            "the public API reports the room size",
            CompactMachinesAPI.getRoomSize(machineCoords) == MACHINE_META);
        GameTestSupport.check(
            "the public API reports the interior size",
            CompactMachinesAPI.getRoomInteriorSize(machineCoords) == size);
        GameTestSupport.check(
            "the public API resolves a room position",
            CompactMachinesAPI.getRoomIdAt(baseX + 1, 41, 1) == machineCoords);

        ChunkCoordinates origin = CompactMachinesAPI.getRoomOrigin(machineCoords);
        GameTestSupport.check(
            "the public API origin matches the generated room",
            origin != null && origin.posX == baseX && origin.posY == 40 && origin.posZ == 0);

        Vec3 interfacePos = CubeTools.getInterfacePosition(machineCoords, MACHINE_META, ForgeDirection.UP);
        GameTestSupport.check(
            "the public API room position contains a plain wall",
            machineWorld.getBlock((int) interfacePos.xCoord, (int) interfacePos.yCoord, (int) interfacePos.zCoord)
                == ModBlocks.innerwall);

        TileEntity machineTile = MinecraftServer.getServer()
            .worldServerForDimension(0)
            .getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z);
        if (machineTile instanceof IRemoteBlockProvider) {
            IRemoteBlockProvider provider = (IRemoteBlockProvider) machineTile;
            ChunkCoordinates connected = provider.getConnectedBlockPosition(ForgeDirection.UP);
            GameTestSupport.check("the machine exposes its connected interface", connected != null);
            GameTestSupport.check(
                "the machine reports the machine dimension for its interface",
                provider.getConnectedDimensionId(ForgeDirection.UP) == ConfigurationHandler.dimensionId);
        } else {
            GameTestSupport.check("the machine implements the public remote block API", false);
        }
    }

    private static void checkSpawnLocation() {
        if (machineCoords < 0 || CompactMachines.instance.machineHandler == null) {
            GameTestSupport.check("a room is available for the spawn check", false);
            return;
        }

        double[] location = CompactMachines.instance.machineHandler.getSpawnLocation(machineCoords);
        GameTestSupport.check("the spawn location has three coordinates", location.length >= 3);

        if (location.length >= 3) {
            int size = Reference.getBoxSize(MACHINE_META);
            AxisAlignedBB box = CubeTools.getBoundingBoxForCube(machineCoords, size);
            GameTestSupport.check(
                "the spawn location is inside the cube",
                box.isVecInside(Vec3.createVectorHelper(location[0], location[1], location[2])));
            GameTestSupport.check("the spawn height is the cube floor", location[1] == 42.0D);
        }
    }

    private static void checkMachineSaveData() {
        if (machineCoords < 0 || CompactMachines.instance.machineHandler == null) {
            GameTestSupport.check("a room is available for the save-data check", false);
            return;
        }

        MachineSaveData data = CompactMachines.instance.machineHandler;
        NBTTagCompound tag = new NBTTagCompound();
        data.writeToNBT(tag);

        MachineSaveData restored = new MachineSaveData("game-test-copy");
        restored.readFromNBT(tag);

        GameTestSupport.check("the room size survives NBT", restored.hasRoomSize(machineCoords));
        if (restored.hasRoomSize(machineCoords)) {
            GameTestSupport
                .check("the restored room size matches", restored.getRoomSize(machineCoords) == MACHINE_META);
        }
        GameTestSupport
            .check("the restored spawn location is available", restored.getSpawnLocation(machineCoords).length >= 3);
    }

    private static void checkEntangleRegistry() {
        if (machineWorld == null || CompactMachines.instance.entangleRegistry == null) {
            GameTestSupport.check("the entangle registry is available", false);
            return;
        }

        EntangleRegistry registry = CompactMachines.instance.entangleRegistry;
        int room = 987654;
        int first = registry.registerMachineTile(room, machineWorld, 1, 64, 1);
        int duplicate = registry.registerMachineTile(room, machineWorld, 1, 64, 1);
        int second = registry.registerMachineTile(room, machineWorld, 2, 64, 1);

        GameTestSupport.check("the first instance id is zero", first == 0);
        GameTestSupport.check("the duplicate keeps the same instance id", duplicate == first);
        GameTestSupport.check("a second position gets the next instance id", second == 1);
        GameTestSupport.check("the room reports remaining machines", registry.hasRemainingMachines(room));
        GameTestSupport.check(
            "both positions are registered",
            registry.getMachinesForCoord(room)
                .size() == 2);

        registry.removeMachineTile(room, machineWorld, 1, 64, 1);
        GameTestSupport.check(
            "removing one position keeps the room",
            registry.hasRemainingMachines(room) && registry.getMachinesForCoord(room)
                .size() == 1);

        registry.removeMachineTile(room, machineWorld, 2, 64, 1);
        GameTestSupport.check("removing the last position empties the room", !registry.hasRemainingMachines(room));
    }

    private static void checkChunkLoading() {
        if (machineCoords < 0) {
            GameTestSupport.check("a room is available for the chunk-loading check", false);
            return;
        }

        boolean expectedLoaded = ConfigurationHandler.chunkLoadingMode != 0;
        GameTestSupport.check(
            "the chunk ticket matches the configured chunk-loading mode",
            ChunkLoadingTools.isCoordChunkLoaded(machineCoords) == expectedLoaded);

        ChunkLoadingTools.disableMachine(machineCoords);
        GameTestSupport.check(
            "disabling a machine releases its chunk ticket",
            !ChunkLoadingTools.isCoordChunkLoaded(machineCoords));
    }

    private static void checkMachineRemoval() {
        if (machineCoords < 0 || CompactMachines.instance.machineHandler == null) {
            GameTestSupport.check("a room is available for the removal check", false);
            return;
        }

        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        EntityPlayerMP player = new EntityPlayerMP(
            MinecraftServer.getServer(),
            overworld,
            new GameProfile(UUID.randomUUID(), "cm-gametest"),
            new ItemInWorldManager(overworld));

        MachineSaveData data = CompactMachines.instance.machineHandler;
        data.setRoomOwnerIfAbsent(machineCoords, player);
        data.setLocked(machineCoords, true);

        EntityPlayerMP intruder = new EntityPlayerMP(
            MinecraftServer.getServer(),
            overworld,
            new GameProfile(UUID.randomUUID(), "cm-gametest-intruder"),
            new ItemInWorldManager(overworld));
        boolean denied = ModBlocks.machine.removedByPlayer(overworld, intruder, MACHINE_X, MACHINE_Y, MACHINE_Z, true);
        GameTestSupport.check("a locked room rejects a non-allowlisted breaker", !denied);
        GameTestSupport.check(
            "a rejected break leaves the room intact",
            CompactMachines.instance.machineHandler.hasRoomSize(machineCoords));

        boolean removed = ModBlocks.machine.removedByPlayer(overworld, player, MACHINE_X, MACHINE_Y, MACHINE_Z, true);
        GameTestSupport.check("the machine can be removed by its owner", removed);
        GameTestSupport.check(
            "the removed machine no longer has room metadata",
            !CompactMachines.instance.machineHandler.hasRoomSize(machineCoords));
        GameTestSupport.check(
            "the removed machine no longer has item storage",
            !org.dave.CompactMachines.handler.SharedStorageHandler.instance(false)
                .storageExists(machineCoords, 0, 0, "item"));
        GameTestSupport.check(
            "the removed machine no longer keeps its chunk loaded",
            !ChunkLoadingTools.isCoordChunkLoaded(machineCoords));
    }

    private static void checkRedstoneTunnel() {
        int baseX = machineCoords * ConfigurationHandler.cubeDistance;
        int x = baseX + 1;
        int y = 41;
        int z = 0;

        boolean placed = new ItemRedstoneTunnelTool()
            .onItemUse(new ItemStack(ModItems.redstonetunneltool), null, machineWorld, x, y, z, 0, 0.5F, 0.5F, 0.5F);
        GameTestSupport.check("the redstone tunnel tool places a redstone tunnel", placed);
        GameTestSupport
            .check("the redstone tunnel block is present", machineWorld.getBlock(x, y, z) == ModBlocks.redstonetunnel);
        TileEntity tile = machineWorld.getTileEntity(x, y, z);
        GameTestSupport.check("the redstone tunnel tile entity is present", tile instanceof TileEntityRedstoneTunnel);
        if (!(tile instanceof TileEntityRedstoneTunnel)) {
            return;
        }

        TileEntityRedstoneTunnel tunnel = (TileEntityRedstoneTunnel) tile;
        GameTestSupport.check(
            "the redstone tunnel is mapped to its room and side",
            CompactMachines.instance.machineHandler.getRedstoneTunnel(machineCoords, ForgeDirection.NORTH.ordinal())
                != null);

        // Input mode: outside redstone should be visible on the inside face.
        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, Blocks.redstone_block, 0, 3);
        int outsidePower = ModBlocks.redstonetunnel
            .isProvidingWeakPower(machineWorld, x, y, z, ForgeDirection.NORTH.ordinal());
        GameTestSupport.check("the redstone tunnel reads outside input", outsidePower > 0);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);

        // Output mode: inside redstone should be visible on the machine face.
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, Blocks.redstone_lamp, 0, 3);
        machineWorld.setBlock(x, y, z + 1, Blocks.powered_repeater, 0, 3);
        tunnel.toggleOutput();
        tunnel.updateEntity();
        int machinePower = ModBlocks.machine
            .isProvidingWeakPower(overworld, MACHINE_X, MACHINE_Y, MACHINE_Z, ForgeDirection.SOUTH.ordinal());
        GameTestSupport.check("the machine exposes redstone tunnel output", machinePower > 0);
        GameTestSupport.check(
            "a lamp on the matching outside face is powered",
            overworld.isBlockIndirectlyGettingPowered(MACHINE_X, MACHINE_Y, MACHINE_Z - 1));
        GameTestSupport.check(
            "the outside lamp changes to its lit block",
            overworld.getBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1) == Blocks.lit_redstone_lamp);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
        machineWorld.setBlockToAir(x, y, z + 1);

        EntityPlayerMP player = new EntityPlayerMP(
            MinecraftServer.getServer(),
            machineWorld,
            new GameProfile(UUID.randomUUID(), "cm-gametest-redstone-tunnel"),
            new ItemInWorldManager(machineWorld));
        player.setSneaking(true);
        boolean removed = new ItemRedstoneTunnelTool()
            .onItemUse(new ItemStack(ModItems.redstonetunneltool), player, machineWorld, x, y, z, 0, 0.5F, 0.5F, 0.5F);
        GameTestSupport.check("sneak-right-click removes a redstone tunnel", removed);
        GameTestSupport.check(
            "removing a redstone tunnel restores the wall",
            machineWorld.getBlock(x, y, z) == ModBlocks.innerwall);
        GameTestSupport.check(
            "removing a redstone tunnel clears its mapping",
            CompactMachines.instance.machineHandler.getRedstoneTunnel(machineCoords, ForgeDirection.NORTH.ordinal())
                == null);

        // East face with a repeater directly against the tunnel: this is the direction-sensitive case.
        int eastX = baseX + Reference.getBoxSize(MACHINE_META);
        int eastY = 41;
        int eastZ = 1;
        boolean eastPlaced = new ItemRedstoneTunnelTool().onItemUse(
            new ItemStack(ModItems.redstonetunneltool),
            null,
            machineWorld,
            eastX,
            eastY,
            eastZ,
            0,
            0.5F,
            0.5F,
            0.5F);
        GameTestSupport.check("the east redstone tunnel can be placed", eastPlaced);
        TileEntity eastTile = machineWorld.getTileEntity(eastX, eastY, eastZ);
        if (eastTile instanceof TileEntityRedstoneTunnel) {
            TileEntityRedstoneTunnel eastTunnel = (TileEntityRedstoneTunnel) eastTile;
            eastTunnel.toggleOutput();
            machineWorld.setBlock(eastX - 1, eastY, eastZ, Blocks.powered_repeater, 1, 3);
            overworld.setBlock(MACHINE_X + 1, MACHINE_Y, MACHINE_Z, Blocks.redstone_lamp, 0, 3);
            eastTunnel.updateEntity();
            GameTestSupport.check(
                "an east-facing repeater powers the east outside lamp",
                overworld.getBlock(MACHINE_X + 1, MACHINE_Y, MACHINE_Z) == Blocks.lit_redstone_lamp);
            overworld.setBlockToAir(MACHINE_X + 1, MACHINE_Y, MACHINE_Z);
            machineWorld.setBlockToAir(eastX - 1, eastY, eastZ);
        } else {
            GameTestSupport.check("the east redstone tunnel tile entity is present", false);
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Recipes, commands and the biome fallback
    // ---------------------------------------------------------------------------------------------------------

    private static void checkRecipes() {
        List<?> recipes = CraftingManager.getInstance()
            .getRecipeList();
        Item machineItem = Item.getItemFromBlock(ModBlocks.machine);

        for (int meta = 0; meta < 6; meta++) {
            boolean found = false;
            for (Object object : recipes) {
                IRecipe recipe = (IRecipe) object;
                ItemStack output = recipe.getRecipeOutput();
                if (output != null && output.getItem() == machineItem && output.getItemDamage() == meta) {
                    found = true;
                    break;
                }
            }
            GameTestSupport.check("a machine recipe exists for metadata " + meta, found);
        }

        GameTestSupport.check("the largest machine recipe is defined", Recipes.getMachineRecipe(5) != null);
        GameTestSupport.check("an out-of-range machine recipe is rejected", Recipes.getMachineRecipe(6) == null);

        boolean psdRecipe = false;
        for (Object object : recipes) {
            ItemStack output = ((IRecipe) object).getRecipeOutput();
            if (output != null && output.getItem() == ModItems.psd) {
                psdRecipe = true;
                break;
            }
        }
        GameTestSupport.check("the shrinking device recipe exists", psdRecipe);
    }

    private static void checkCommand() {
        Map<String, ICommand> commands = MinecraftServer.getServer()
            .getCommandManager()
            .getCommands();
        GameTestSupport.check("the setCMCoords command is registered", commands.containsKey("setCMCoords"));
        GameTestSupport.check("the compactmachines command is registered", commands.containsKey("compactmachines"));
    }

    private static void checkBiome() {
        GameTestSupport.check(
            "the configured default biome resolves",
            WorldUtils.getBiomeByName(ConfigurationHandler.defaultBiome) != null);
    }

    private static void checkIC2Energy(TileEntityTunnel tunnel) {
        if (!Reference.IC2_AVAILABLE) {
            return;
        }

        int x = tunnel.xCoord;
        int y = tunnel.yCoord;
        int z = tunnel.zCoord;
        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        TileEntity machineTile = overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z);

        if (tunnel.getStorageEU() != null) {
            tunnel.getStorageEU()
                .extractEU(Integer.MAX_VALUE, false);
        }
        TestEUSink outsideSink = new TestEUSink(1000.0D, 2);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, outsideSink);
        GameTestSupport
            .check("the tunnel accepts an EU sink connection", tunnel.acceptsEnergyFrom(tunnel, ForgeDirection.SOUTH));
        GameTestSupport.check("the tunnel reports the sink demand", tunnel.getDemandedEnergy() == 1000.0D);
        GameTestSupport.check("the tunnel reports the sink tier", tunnel.getSinkTier() == 2);
        double leftover = tunnel.injectEnergy(ForgeDirection.SOUTH, 400.0D, 128.0D);
        GameTestSupport.check(
            "EU inserted into the tunnel reaches the outside sink",
            leftover == 0.0D && outsideSink.stored == 400.0D);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);

        TestEUSink insideSink = new TestEUSink(1000.0D, 2);
        machineWorld.setBlock(x, y, z + 1, ModBlocks.tunnel, 0, 3);
        machineWorld.setTileEntity(x, y, z + 1, insideSink);
        if (machineTile instanceof TileEntityMachine) {
            TileEntityMachine machineEntity = (TileEntityMachine) machineTile;
            if (machineEntity.getStorageEU(ForgeDirection.NORTH.ordinal()) != null) {
                machineEntity.getStorageEU(ForgeDirection.NORTH.ordinal())
                    .extractEU(Integer.MAX_VALUE, false);
            }
            GameTestSupport.check(
                "the machine face accepts an EU sink connection",
                machineEntity.acceptsEnergyFrom(machineEntity, ForgeDirection.NORTH));
            double machineLeftover = machineEntity.injectEnergy(ForgeDirection.NORTH, 300.0D, 128.0D);
            GameTestSupport.check(
                "EU inserted into the machine face reaches the inside sink",
                machineLeftover == 0.0D && insideSink.stored == 300.0D);
        }
        machineWorld.setBlockToAir(x, y, z + 1);

        TestEUSource outsideSource = new TestEUSource(500.0D, 2);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, outsideSource);
        GameTestSupport
            .check("the tunnel emits EU to an outside receiver", tunnel.emitsEnergyTo(tunnel, ForgeDirection.SOUTH));
        GameTestSupport.check("the tunnel reports the outside EU offer", tunnel.getOfferedEnergy() == 500.0D);
        tunnel.drawEnergy(200.0D);
        GameTestSupport.check("drawing EU drains the outside source", outsideSource.stored == 300.0D);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);

        TestEUSource insideSource = new TestEUSource(500.0D, 2);
        machineWorld.setBlock(x, y, z + 1, ModBlocks.tunnel, 0, 3);
        machineWorld.setTileEntity(x, y, z + 1, insideSource);
        if (machineTile instanceof TileEntityMachine) {
            TileEntityMachine machineEntity = (TileEntityMachine) machineTile;
            GameTestSupport.check(
                "the machine face emits EU to an inside receiver",
                machineEntity.emitsEnergyTo(machineEntity, ForgeDirection.NORTH));
            GameTestSupport
                .check("the machine reports the inside EU offer", machineEntity.getOfferedEnergy() == 500.0D);
            machineEntity.drawEnergy(200.0D);
            GameTestSupport.check("drawing EU drains the inside source", insideSource.stored == 300.0D);
        }
        machineWorld.setBlockToAir(x, y, z + 1);

        MachineSaveData cableData = CompactMachines.instance.machineHandler;
        cableData.extractEUToInside(machineCoords, ForgeDirection.NORTH.ordinal(), Double.MAX_VALUE);
        cableData.extractEUToOutside(machineCoords, ForgeDirection.NORTH.ordinal(), Double.MAX_VALUE);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, new TestEUCable());
        GameTestSupport.check(
            "the tunnel accepts an EU cable connection without a sink endpoint",
            tunnel.acceptsEnergyFrom(tunnel, ForgeDirection.SOUTH));
        GameTestSupport.check(
            "the tunnel reports the cable EU tier",
            tunnel.getSinkTier() == IC2EnergyHelper.MAX_CABLE_TIER
                && tunnel.getSourceTier() == IC2EnergyHelper.MAX_CABLE_TIER);
        double cableLeftover = tunnel.injectEnergy(ForgeDirection.SOUTH, 120.0D, 512.0D);
        GameTestSupport.check(
            "EU from an inside cable is handed to the shared link",
            cableLeftover == 0.0D && cableData.getEUToOutside(machineCoords, ForgeDirection.NORTH.ordinal()) == 120.0D);
        if (machineTile instanceof TileEntityMachine) {
            TileEntityMachine machineEntity = (TileEntityMachine) machineTile;
            GameTestSupport
                .check("the machine offers cable EU to the outside", machineEntity.getOfferedEnergy() == 120.0D);
            machineEntity.drawEnergy(20.0D);
            GameTestSupport.check(
                "drawing cable EU drains the shared link",
                cableData.getEUToOutside(machineCoords, ForgeDirection.NORTH.ordinal()) == 100.0D);

            cableData.extractEUToInside(machineCoords, ForgeDirection.NORTH.ordinal(), Double.MAX_VALUE);
            cableData.extractEUToOutside(machineCoords, ForgeDirection.NORTH.ordinal(), Double.MAX_VALUE);
            double machineCableLeftover = machineEntity.injectEnergy(ForgeDirection.SOUTH, 80.0D, 512.0D);
            GameTestSupport.check(
                "EU from an outside cable reaches the shared link",
                machineCableLeftover == 0.0D
                    && cableData.getEUToInside(machineCoords, ForgeDirection.NORTH.ordinal()) == 80.0D);
            GameTestSupport.check("the tunnel offers cable EU to the inside", tunnel.getOfferedEnergy() == 80.0D);
            GameTestSupport.check(
                "the opposite-side cable direction still resolves the tunnel",
                machineEntity.acceptsEnergyFrom(machineEntity, ForgeDirection.SOUTH));
        }
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
    }

    private static void checkThermalDynamicsConnection(WorldServer world, int x, int y, int z, ForgeDirection side,
        String label, Block itemDuctBlock) {
        if (world == null || itemDuctBlock == null) {
            return;
        }

        world.setBlock(x, y, z, itemDuctBlock, 0, 3);
        TileEntity tile = world.getTileEntity(x, y, z);
        boolean isItemDuct = tile != null && tile.getClass()
            .getName()
            .equals("cofh.thermaldynamics.duct.item.TileItemDuct");
        if (!isItemDuct) {
            world.setBlockToAir(x, y, z);
            return;
        }

        try {
            tile.getClass()
                .getMethod("onNeighborBlockChange")
                .invoke(tile);
            Object types = tile.getClass()
                .getField("neighborTypes")
                .get(tile);
            Object neighbor = java.lang.reflect.Array.get(types, side.ordinal());
            GameTestSupport.check(
                "Thermal Dynamics connects an item duct to the " + label,
                neighbor != null && !"NONE".equals(neighbor.toString()));
        } catch (Exception e) {
            GameTestSupport.check("Thermal Dynamics item duct connection check failed: " + e, false);
        } finally {
            world.setBlockToAir(x, y, z);
        }
    }

    private static void checkItemDuctBridge() {
        ItemSharedStorage storage = new ItemSharedStorage(new SharedStorageHandler(true), 0, 0);
        storage.setInventorySlotContents(0, new ItemStack(new Item(), 7));
        TestItemDuct duct = new TestItemDuct();

        storage.hopToTileEntity(duct, false);

        GameTestSupport.check("the item duct bridge inserts the buffer stack", duct.inserted == 7);
        GameTestSupport.check("the item duct bridge drains the buffer", storage.getStackInSlot(0) == null);
    }

    private static final class TestEUCable extends TileEntity {
    }

    private static final class TestEUSink extends TileEntity implements IEnergySink {

        private final double capacity;
        private final int tier;
        private double stored;

        private TestEUSink(double capacity, int tier) {
            this.capacity = capacity;
            this.tier = tier;
        }

        @Override
        public boolean acceptsEnergyFrom(TileEntity emitter, ForgeDirection direction) {
            return true;
        }

        @Override
        public double getDemandedEnergy() {
            return Math.max(0.0D, capacity - stored);
        }

        @Override
        public int getSinkTier() {
            return tier;
        }

        @Override
        public double injectEnergy(ForgeDirection from, double amount, double voltage) {
            double accepted = Math.min(amount, capacity - stored);
            stored += accepted;
            return amount - accepted;
        }
    }

    private static final class TestEUSource extends TileEntity implements IEnergySource {

        private final int tier;
        private double stored;

        private TestEUSource(double stored, int tier) {
            this.stored = stored;
            this.tier = tier;
        }

        @Override
        public boolean emitsEnergyTo(TileEntity receiver, ForgeDirection direction) {
            return true;
        }

        @Override
        public double getOfferedEnergy() {
            return stored;
        }

        @Override
        public void drawEnergy(double amount) {
            stored = Math.max(0.0D, stored - amount);
        }

        @Override
        public int getSourceTier() {
            return tier;
        }
    }

    private static final class TestEnergyHandler extends TileEntity implements IEnergyHandler {

        private final int capacity;
        private int stored;

        private TestEnergyHandler(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public boolean canConnectEnergy(ForgeDirection from) {
            return true;
        }

        @Override
        public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
            int accepted = Math.min(maxReceive, capacity - stored);
            if (!simulate) {
                stored += accepted;
            }
            return accepted;
        }

        @Override
        public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
            int extracted = Math.min(maxExtract, stored);
            if (!simulate) {
                stored -= extracted;
            }
            return extracted;
        }

        @Override
        public int getEnergyStored(ForgeDirection from) {
            return stored;
        }

        @Override
        public int getMaxEnergyStored(ForgeDirection from) {
            return capacity;
        }
    }

    private static final class TestFluidHandler extends TileEntity implements IFluidHandler {

        private final FluidTank tank;

        private TestFluidHandler(int capacity) {
            tank = new FluidTank(capacity);
        }

        @Override
        public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
            return tank.fill(resource, doFill);
        }

        @Override
        public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
            return tank.drain(resource.amount, doDrain);
        }

        @Override
        public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
            return tank.drain(maxDrain, doDrain);
        }

        @Override
        public boolean canFill(ForgeDirection from, Fluid fluid) {
            return true;
        }

        @Override
        public boolean canDrain(ForgeDirection from, Fluid fluid) {
            return true;
        }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection from) {
            return new FluidTankInfo[] { tank.getInfo() };
        }
    }

    private static final class TestInventory extends TileEntity implements IInventory {

        private final ItemStack[] stacks;

        private TestInventory(int size) {
            stacks = new ItemStack[size];
        }

        @Override
        public int getSizeInventory() {
            return stacks.length;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return stacks[slot];
        }

        @Override
        public ItemStack decrStackSize(int slot, int amount) {
            ItemStack stack = stacks[slot];
            if (stack == null) {
                return null;
            }
            if (stack.stackSize <= amount) {
                stacks[slot] = null;
                return stack;
            }
            return stack.splitStack(amount);
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int slot) {
            ItemStack stack = stacks[slot];
            stacks[slot] = null;
            return stack;
        }

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack) {
            stacks[slot] = stack;
            markDirty();
        }

        @Override
        public String getInventoryName() {
            return "cm-gametest-outside";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return false;
        }

        @Override
        public int getInventoryStackLimit() {
            return 64;
        }

        @Override
        public boolean isUseableByPlayer(EntityPlayer player) {
            return false;
        }

        @Override
        public void openInventory() {}

        @Override
        public void closeInventory() {}

        @Override
        public boolean isItemValidForSlot(int slot, ItemStack stack) {
            return true;
        }
    }

    private static final class TestItemDuct extends TileEntity implements IItemDuct {

        private int inserted;
        private ForgeDirection lastFrom;

        @Override
        public ItemStack insertItem(ForgeDirection from, ItemStack stack) {
            inserted += stack.stackSize;
            lastFrom = from;
            return null;
        }
    }
}
