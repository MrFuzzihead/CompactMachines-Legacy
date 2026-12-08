package org.dave.CompactMachines.gametest;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.command.ICommand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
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
import net.minecraft.world.World;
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
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.init.ModItems;
import org.dave.CompactMachines.init.Recipes;
import org.dave.CompactMachines.integration.appeng.AESharedStorage;
import org.dave.CompactMachines.integration.ic2.IC2EnergyHelper;
import org.dave.CompactMachines.integration.item.BuildCraftPowerIntegration;
import org.dave.CompactMachines.integration.item.ItemPipeIntegration;
import org.dave.CompactMachines.item.ItemBlockMachine;
import org.dave.CompactMachines.item.ItemTunnel;
import org.dave.CompactMachines.machines.EntangleRegistry;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.machines.tools.ChunkLoadingTools;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.machines.world.WorldProviderMachines;
import org.dave.CompactMachines.network.MachineNameService;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;
import org.dave.CompactMachines.utility.WorldUtils;

import com.mojang.authlib.GameProfile;

import appeng.api.AEApi;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.util.AEColor;
import appeng.parts.PartPlacement;
import buildcraft.api.transport.IPipeTile;
import cofh.api.energy.IEnergyHandler;
import cofh.api.transport.IItemDuct;
import cpw.mods.fml.common.Loader;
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

        return GameTestSupport.failures();
    }

    // ---------------------------------------------------------------------------------------------------------
    // Registries
    // ---------------------------------------------------------------------------------------------------------

    private static void checkRegistries() {
        Block[] blocks = { ModBlocks.machine, ModBlocks.innerwall, ModBlocks.innerwalldecor,
            ModBlocks.innerwallcreative, ModBlocks.resizingcube, ModBlocks.tunnel };
        for (Block block : blocks) {
            String name = block == null ? null
                : GameData.getBlockRegistry()
                    .getNameForObject(block);
            GameTestSupport.check(
                "block registered: " + name,
                name != null && name.toLowerCase()
                    .startsWith(Reference.MOD_ID.toLowerCase() + ":"));
        }

        Item[] items = { ModItems.psd, ModItems.shrinker, ModItems.enlarger, ModItems.tunnel };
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
        GameTestSupport.check("tunnel item is an ItemTunnel", ModItems.tunnel instanceof ItemTunnel);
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
                "the " + direction + " face has no preset tile entity",
                machineWorld.getTileEntity(x, y, z) == null);
        }

        checkManualWallTunnel();
        checkAllTunnelFaces();
        checkBuildCraftPowerPipe();
        checkBuildCraftItemPipe();
        checkBuildCraftFluidPipe();
        checkRedstoneTunnel();

        // The inside of the cube is one block narrower than the wall-to-wall bounding box.
        GameTestSupport.check(
            "the interface is on the cube boundary",
            CubeTools.getBoundingBoxForCube(machineCoords, size)
                .isVecInside(CubeTools.getInterfacePosition(machineCoords, MACHINE_META, ForgeDirection.UP)));
    }

    private static void checkAllTunnelFaces() {
        if (machineCoords < 0 || machineWorld == null) {
            GameTestSupport.check("a room is available for the all-face tunnel checks", false);
            return;
        }

        TileEntity overworldMachine = MinecraftServer.getServer()
            .worldServerForDimension(0)
            .getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z);
        if (!(overworldMachine instanceof TileEntityMachine)) {
            GameTestSupport.check("the machine tile is available for the all-face tunnel checks", false);
            return;
        }

        TileEntityMachine machine = (TileEntityMachine) overworldMachine;
        MachineSaveData data = CompactMachines.instance.machineHandler;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            Vec3 wall = CubeTools.getInterfacePosition(machineCoords, MACHINE_META, direction);
            int x = (int) wall.xCoord;
            int y = (int) wall.yCoord;
            int z = (int) wall.zCoord;

            boolean placed = placeTunnel(machineWorld, x, y, z, null);
            GameTestSupport.check("the tunnel item places a tunnel on the " + direction + " face", placed);
            TileEntity tunnelTile = machineWorld.getTileEntity(x, y, z);
            GameTestSupport
                .check("the " + direction + " face has a tunnel tile", tunnelTile instanceof TileEntityTunnel);
            if (!(tunnelTile instanceof TileEntityTunnel)) {
                continue;
            }
            TileEntityTunnel tunnel = (TileEntityTunnel) tunnelTile;
            GameTestSupport.check("the " + direction + " tunnel records its side", tunnel.side == direction.ordinal());
            GameTestSupport.check(
                "the " + direction + " tunnel is linked in room data",
                data.getTunnel(machineCoords, direction.ordinal()) != null);

            int outsideX = MACHINE_X + direction.offsetX;
            int outsideY = MACHINE_Y + direction.offsetY;
            int outsideZ = MACHINE_Z + direction.offsetZ;
            TestInventory outside = new TestInventory(2);
            WorldServer overworld = MinecraftServer.getServer()
                .worldServerForDimension(0);
            overworld.setBlock(outsideX, outsideY, outsideZ, ModBlocks.tunnel, 0, 3);
            overworld.setTileEntity(outsideX, outsideY, outsideZ, outside);

            tunnel.getAccessibleSlotsFromSide(direction.ordinal());
            tunnel.setInventorySlotContents(0, new ItemStack(Items.apple, 3));
            GameTestSupport.check(
                "the " + direction + " tunnel writes items to the matching machine face",
                outside.getStackInSlot(0) != null && outside.getStackInSlot(0).stackSize == 3);
            GameTestSupport.check(
                "the " + direction + " tunnel uses the opposite outside side",
                outside.lastSide == direction.getOpposite());

            ForgeDirection interior = direction.getOpposite();
            TestInventory inside = new TestInventory(2);
            machineWorld
                .setBlock(x + interior.offsetX, y + interior.offsetY, z + interior.offsetZ, ModBlocks.tunnel, 0, 3);
            machineWorld.setTileEntity(x + interior.offsetX, y + interior.offsetY, z + interior.offsetZ, inside);
            int[] slots = machine.getAccessibleSlotsFromSide(direction.ordinal());
            GameTestSupport.check("the machine exposes the " + direction + " inside inventory", slots.length == 2);
            if (slots.length == 2) {
                machine.setInventorySlotContents(slots[0], new ItemStack(Items.apple, 2));
                GameTestSupport.check(
                    "the machine writes items to the " + direction + " inside inventory",
                    inside.getStackInSlot(0) != null && inside.getStackInSlot(0).stackSize == 2);
                GameTestSupport.check("the machine uses the matching inside side", inside.lastSide == direction);
            }

            EntityPlayerMP player = new EntityPlayerMP(
                MinecraftServer.getServer(),
                machineWorld,
                new GameProfile(
                    UUID.randomUUID(),
                    "cm-gametest-face-" + direction.name()
                        .toLowerCase()),
                new ItemInWorldManager(machineWorld));
            player.dimension = ConfigurationHandler.dimensionId;
            player.setSneaking(true);
            player.setPosition(x + 0.5D, y, z + interior.offsetZ + 0.5D);
            boolean removed = removeTunnel(machineWorld, x, y, z, player);
            GameTestSupport.check("the " + direction + " tunnel can be removed", removed);
            GameTestSupport
                .check("the " + direction + " wall is restored", machineWorld.getBlock(x, y, z) == ModBlocks.innerwall);
            GameTestSupport.check(
                "the " + direction + " tunnel link is cleared",
                data.getTunnel(machineCoords, direction.ordinal()) == null);
            GameTestSupport.check(
                "the " + direction + " machine face closes after removal",
                machine.getAccessibleSlotsFromSide(direction.ordinal()).length == 0);

            overworld.setBlockToAir(outsideX, outsideY, outsideZ);
            machineWorld.setBlockToAir(x + interior.offsetX, y + interior.offsetY, z + interior.offsetZ);
        }
    }

    private static void checkManualWallTunnel() {
        int baseX = machineCoords * ConfigurationHandler.cubeDistance;
        int x = baseX + 1;
        int y = 41;
        int z = 0;

        GameTestSupport.check(
            "the north wall is available for the tunnel check",
            machineWorld.getBlock(x, y, z) == ModBlocks.innerwall);
        EntityPlayerMP placer = new EntityPlayerMP(
            MinecraftServer.getServer(),
            machineWorld,
            new GameProfile(UUID.randomUUID(), "cm-gametest-tunnel-place"),
            new ItemInWorldManager(machineWorld));
        placer.dimension = ConfigurationHandler.dimensionId;
        ItemStack tunnelStack = new ItemStack(ModBlocks.tunnel, 2);
        boolean converted = ModItems.tunnel.onItemUse(tunnelStack, placer, machineWorld, x, y, z, 0, 0.5F, 0.5F, 0.5F);
        GameTestSupport.check("the tunnel item converts an inner wall", converted);
        GameTestSupport.check("placing a tunnel consumes one tunnel item", tunnelStack.stackSize == 1);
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

        boolean duplicate = placeTunnel(machineWorld, x, y, z, null);
        GameTestSupport.check("a second tunnel on the same face is rejected", !duplicate);

        ModBlocks.tunnel.onBlockClicked(machineWorld, x, y, z, placer);
        GameTestSupport
            .check("a normal left-click does not remove a tunnel", machineWorld.getBlock(x, y, z) == ModBlocks.tunnel);
        placer.setSneaking(true);
        placer.inventory.mainInventory[0] = new ItemStack(Items.apple);
        ModBlocks.tunnel.onBlockClicked(machineWorld, x, y, z, placer);
        GameTestSupport.check(
            "sneak-left-click while holding an item does not remove a tunnel",
            machineWorld.getBlock(x, y, z) == ModBlocks.tunnel);
        placer.inventory.mainInventory[0] = null;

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
        int[] outsideSlots = tunnel.getAccessibleSlotsFromSide(ForgeDirection.SOUTH.ordinal());
        GameTestSupport.check("the tunnel exposes the outside inventory slots", outsideSlots.length == 2);
        GameTestSupport.check(
            "the tunnel asks the outside inventory for its interior side",
            outside.lastSide == ForgeDirection.SOUTH);
        tile.markDirty();

        ItemStack inserted = new ItemStack(Items.apple, 3);
        tunnel.setInventorySlotContents(0, inserted);
        GameTestSupport.check(
            "items inserted into the tunnel appear in the outside inventory",
            outside.getStackInSlot(0) == inserted);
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

        TestFluidHandler outsideFluid = new TestFluidHandler(4000);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, outsideFluid);
        FluidStack water = new FluidStack(FluidRegistry.WATER, 1000);
        int fluidFilled = tunnel.fill(ForgeDirection.SOUTH, water, true);
        GameTestSupport.check(
            "fluid inserted into the tunnel reaches the outside tank",
            fluidFilled == 1000 && outsideFluid.tank.getFluidAmount() == 1000);
        GameTestSupport.check(
            "the tunnel fills the outside tank from its interior side",
            outsideFluid.lastSide == ForgeDirection.SOUTH);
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
                "the machine asks the inside inventory for its outer side",
                inside.lastSide == ForgeDirection.NORTH);
            GameTestSupport.check(
                "the existing tunnel link is repaired after the backfill",
                CompactMachines.instance.machineHandler.getTunnel(machineCoords, ForgeDirection.NORTH.ordinal())
                    != null);

            if (machineSlots.length == 2) {
                machineEntity.setInventorySlotContents(machineSlots[0], new ItemStack(Items.apple, 4));
                GameTestSupport.check(
                    "items inserted into the machine face reach the inside inventory",
                    inside.getStackInSlot(0) != null && inside.getStackInSlot(0).stackSize == 4);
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
            int machineFilled = machineEntity.fill(ForgeDirection.NORTH, water, true);
            GameTestSupport.check(
                "fluid inserted into the machine face reaches the inside tank",
                machineFilled == 1000 && insideFluid.tank.getFluidAmount() == 1000);
            GameTestSupport.check(
                "the machine fills the inside tank from its outer side",
                insideFluid.lastSide == ForgeDirection.NORTH);
            FluidStack machineDrained = machineEntity.drain(ForgeDirection.NORTH, 250, true);
            GameTestSupport.check(
                "fluid drained through the machine face comes from the inside tank",
                machineDrained != null && machineDrained.amount == 250 && insideFluid.tank.getFluidAmount() == 750);
        }
        machineWorld.setBlockToAir(x, y, z + 1);

        TestEnergyHandler outsideEnergy = new TestEnergyHandler(2000);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, outsideEnergy);
        GameTestSupport
            .check("the tunnel reports a direct RF connection", tunnel.canConnectEnergy(ForgeDirection.SOUTH));
        int rfFilled = tunnel.receiveEnergy(ForgeDirection.SOUTH, 400, false);
        GameTestSupport.check(
            "RF inserted into the tunnel reaches the outside energy handler",
            rfFilled == 400 && outsideEnergy.stored == 400);
        GameTestSupport
            .check("the tunnel receives RF from its interior side", outsideEnergy.lastSide == ForgeDirection.SOUTH);
        int rfExtracted = tunnel.extractEnergy(ForgeDirection.SOUTH, 150, false);
        GameTestSupport.check(
            "RF extracted through the tunnel comes from the outside handler",
            rfExtracted == 150 && outsideEnergy.stored == 250);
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
            int machineRfFilled = machineEntity.receiveEnergy(ForgeDirection.NORTH, 300, false);
            GameTestSupport.check(
                "RF inserted into the machine face reaches the inside energy handler",
                machineRfFilled == 300 && insideEnergy.stored == 300);
            GameTestSupport
                .check("the machine receives RF from its outer side", insideEnergy.lastSide == ForgeDirection.NORTH);
            int machineRfExtracted = machineEntity.extractEnergy(ForgeDirection.NORTH, 100, false);
            GameTestSupport.check(
                "RF extracted through the machine face comes from the inside handler",
                machineRfExtracted == 100 && insideEnergy.stored == 200);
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
        checkAE2GridBridge(tunnel);
        checkAE2CableConnection(tunnel);
        checkAE2DeviceChain(tunnel);
        checkMekanismGas(tunnel);
        checkBotania(tunnel);
        checkProjectRed(tunnel);
        checkPneumaticCraft(tunnel);
        checkThaumcraft(tunnel);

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
        boolean removed = ModBlocks.tunnel.onBlockActivated(machineWorld, x, y, z, player, 0, 0.5F, 0.5F, 0.5F);
        GameTestSupport.check("sneak-right-click removes a tile-less legacy tunnel", removed);
        GameTestSupport.check(
            "the removed wall tunnel restores the inner wall",
            machineWorld.getBlock(x, y, z) == ModBlocks.innerwall);
        EntityItem returnedTunnel = null;
        for (Object entity : machineWorld.loadedEntityList) {
            if (entity instanceof EntityItem && ((EntityItem) entity).getEntityItem()
                .getItem() == ModItems.tunnel) {
                returnedTunnel = (EntityItem) entity;
                break;
            }
        }
        GameTestSupport.check("removing a tunnel spawns the tunnel item for pickup", returnedTunnel != null);
        if (returnedTunnel != null) {
            returnedTunnel.setDead();
        }
        GameTestSupport.check(
            "removing a wall tunnel clears its room-face link",
            CompactMachines.instance.machineHandler.getTunnel(machineCoords, ForgeDirection.NORTH.ordinal()) == null);
        if (Reference.AE_AVAILABLE) {
            AESharedStorage aeStorage = (AESharedStorage) org.dave.CompactMachines.handler.SharedStorageHandler
                .instance(false)
                .getStorage(machineCoords, ForgeDirection.NORTH.ordinal(), "appeng");
            GameTestSupport.check(
                "removing a wall tunnel destroys its AE2 interface node",
                aeStorage != null && aeStorage.interfaceNode == null);
        }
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
        GameTestSupport.check("a second machine for the same room is rejected", second == -1);
        GameTestSupport.check("the room reports its one machine", registry.hasRemainingMachines(room));
        GameTestSupport.check(
            "only one position is registered",
            registry.getMachinesForCoord(room)
                .size() == 1);

        registry.removeMachineTile(room, machineWorld, 1, 64, 1);
        GameTestSupport.check("removing the machine empties the room", !registry.hasRemainingMachines(room));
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

        TileEntityMachine machine = (TileEntityMachine) overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z);
        MachineNameService.apply(player, machineCoords, "Storage Room");
        GameTestSupport.check(
            "the machine owner can rename the machine",
            machine != null && "Storage Room".equals(machine.getCustomName()));

        EntityPlayerMP intruder = new EntityPlayerMP(
            MinecraftServer.getServer(),
            overworld,
            new GameProfile(UUID.randomUUID(), "cm-gametest-intruder"),
            new ItemInWorldManager(overworld));
        MachineNameService.apply(intruder, machineCoords, "Intruder Name");
        GameTestSupport.check(
            "a non-owner cannot rename the machine",
            machine != null && "Storage Room".equals(machine.getCustomName()));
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

    private static void checkBuildCraftPowerPipe() {
        if (!Loader.isModLoaded("BuildCraft|Transport")) {
            return;
        }

        Item pipeItem = (Item) GameData.getItemRegistry()
            .getObject("BuildCraft|Transport:item.buildcraftPipe.pipepowerstone");
        GameTestSupport.check("the BuildCraft stone kinesis pipe item is registered", pipeItem != null);
        if (pipeItem == null) {
            return;
        }

        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        EntityPlayerMP player = new EntityPlayerMP(
            MinecraftServer.getServer(),
            overworld,
            new GameProfile(UUID.randomUUID(), "cm-gametest-bc-power"),
            new ItemInWorldManager(overworld));
        player.dimension = 0;
        player.setPosition(MACHINE_X + 0.5D, MACHINE_Y, MACHINE_Z - 0.5D);

        ItemStack stack = new ItemStack(pipeItem);
        boolean placed = stack.tryPlaceItemIntoWorld(
            player,
            overworld,
            MACHINE_X,
            MACHINE_Y,
            MACHINE_Z,
            ForgeDirection.NORTH.ordinal(),
            0.5F,
            0.5F,
            0.5F);
        GameTestSupport.check("the BuildCraft stone kinesis pipe is placed", placed);
        TileEntity pipeTile = overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
        GameTestSupport.check("the BuildCraft power pipe tile is present", pipeTile instanceof IPipeTile);
        if (pipeTile instanceof IPipeTile) {
            GameTestSupport.check(
                "the BuildCraft power pipe reports the power type",
                ((IPipeTile) pipeTile).getPipeType() == IPipeTile.PipeType.POWER);
            GameTestSupport.check(
                "the BuildCraft power pipe exposes an RF sink adapter",
                BuildCraftPowerIntegration.asEnergyHandler(pipeTile, ForgeDirection.SOUTH) != null);
        }
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
    }

    private static TileEntity placeBuildCraftPipe(String itemName) {
        Item pipeItem = (Item) GameData.getItemRegistry()
            .getObject(itemName);
        if (pipeItem == null) {
            return null;
        }

        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        EntityPlayerMP player = new EntityPlayerMP(
            MinecraftServer.getServer(),
            overworld,
            new GameProfile(UUID.randomUUID(), "cm-gametest-bc-pipe"),
            new ItemInWorldManager(overworld));
        player.dimension = 0;
        player.setPosition(MACHINE_X + 0.5D, MACHINE_Y, MACHINE_Z - 0.5D);
        boolean placed = new ItemStack(pipeItem).tryPlaceItemIntoWorld(
            player,
            overworld,
            MACHINE_X,
            MACHINE_Y,
            MACHINE_Z,
            ForgeDirection.NORTH.ordinal(),
            0.5F,
            0.5F,
            0.5F);
        return placed ? overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1) : null;
    }

    private static void checkBuildCraftItemPipe() {
        if (!Loader.isModLoaded("BuildCraft|Transport")) {
            return;
        }

        TileEntity pipeTile = placeBuildCraftPipe("BuildCraft|Transport:item.buildcraftPipe.pipeitemsstone");
        GameTestSupport.check("the BuildCraft item pipe tile is present", pipeTile instanceof IPipeTile);
        if (pipeTile instanceof IPipeTile) {
            GameTestSupport.check(
                "the BuildCraft item pipe reports the item type",
                ((IPipeTile) pipeTile).getPipeType() == IPipeTile.PipeType.ITEM);
            GameTestSupport.check(
                "the BuildCraft item pipe exposes an insertion adapter",
                ItemPipeIntegration.asInventory(pipeTile, ForgeDirection.SOUTH) != null);
        }
        MinecraftServer.getServer()
            .worldServerForDimension(0)
            .setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
    }

    private static void checkBuildCraftFluidPipe() {
        if (!Loader.isModLoaded("BuildCraft|Transport")) {
            return;
        }

        TileEntity pipeTile = placeBuildCraftPipe("BuildCraft|Transport:item.buildcraftPipe.pipefluidsstone");
        GameTestSupport.check("the BuildCraft fluid pipe tile is present", pipeTile instanceof IPipeTile);
        if (pipeTile instanceof IPipeTile) {
            GameTestSupport.check(
                "the BuildCraft fluid pipe reports the fluid type",
                ((IPipeTile) pipeTile).getPipeType() == IPipeTile.PipeType.FLUID);
            GameTestSupport.check(
                "the BuildCraft fluid pipe exposes the standard fluid handler",
                pipeTile instanceof IFluidHandler);
        }
        MinecraftServer.getServer()
            .worldServerForDimension(0)
            .setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
    }

    private static void checkRedstoneTunnel() {
        int baseX = machineCoords * ConfigurationHandler.cubeDistance;
        int x = baseX + 1;
        int y = 41;
        int z = 0;

        boolean placed = placeTunnel(machineWorld, x, y, z, null);
        GameTestSupport.check("the universal tunnel item places a redstone-capable tunnel", placed);
        GameTestSupport
            .check("the universal tunnel block is present", machineWorld.getBlock(x, y, z) == ModBlocks.tunnel);
        TileEntity tile = machineWorld.getTileEntity(x, y, z);
        GameTestSupport.check("the universal tunnel tile has redstone support", tile instanceof TileEntityTunnel);
        if (!(tile instanceof TileEntityTunnel)) {
            return;
        }

        TileEntityTunnel tunnel = (TileEntityTunnel) tile;
        GameTestSupport.check(
            "the universal tunnel is mapped to its room and side",
            CompactMachines.instance.machineHandler.getTunnel(machineCoords, ForgeDirection.NORTH.ordinal()) != null);

        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, Blocks.redstone_block, 0, 3);
        int outsidePower = ModBlocks.tunnel.isProvidingWeakPower(machineWorld, x, y, z, ForgeDirection.NORTH.ordinal());
        GameTestSupport.check("the universal tunnel reads outside redstone input", outsidePower > 0);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);

        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, Blocks.redstone_lamp, 0, 3);
        machineWorld.setBlock(x, y, z + 1, Blocks.powered_repeater, 0, 3);
        tunnel.toggleRedstoneOutput();
        tunnel.updateEntity();
        int machinePower = ModBlocks.machine
            .isProvidingWeakPower(overworld, MACHINE_X, MACHINE_Y, MACHINE_Z, ForgeDirection.SOUTH.ordinal());
        GameTestSupport.check("the universal tunnel exposes redstone output", machinePower > 0);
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
            new GameProfile(UUID.randomUUID(), "cm-gametest-universal-redstone"),
            new ItemInWorldManager(machineWorld));
        player.setSneaking(true);
        boolean removed = removeTunnel(machineWorld, x, y, z, player);
        GameTestSupport.check("sneak-left-click removes the universal tunnel", removed);
        GameTestSupport.check(
            "removing the universal tunnel restores the wall",
            machineWorld.getBlock(x, y, z) == ModBlocks.innerwall);
        GameTestSupport.check(
            "removing the universal tunnel clears its mapping",
            CompactMachines.instance.machineHandler.getTunnel(machineCoords, ForgeDirection.NORTH.ordinal()) == null);

        // East face with a repeater directly against the tunnel: direction-sensitive case.
        int eastX = baseX + Reference.getBoxSize(MACHINE_META);
        int eastY = 41;
        int eastZ = 1;
        boolean eastPlaced = placeTunnel(machineWorld, eastX, eastY, eastZ, null);
        GameTestSupport.check("the east universal tunnel can be placed", eastPlaced);
        TileEntity eastTile = machineWorld.getTileEntity(eastX, eastY, eastZ);
        if (eastTile instanceof TileEntityTunnel) {
            TileEntityTunnel eastTunnel = (TileEntityTunnel) eastTile;
            eastTunnel.toggleRedstoneOutput();
            machineWorld.setBlock(eastX - 1, eastY, eastZ, Blocks.powered_repeater, 1, 3);
            overworld.setBlock(MACHINE_X + 1, MACHINE_Y, MACHINE_Z, Blocks.redstone_lamp, 0, 3);
            eastTunnel.updateEntity();
            GameTestSupport.check(
                "an east-facing repeater powers the east outside lamp",
                overworld.getBlock(MACHINE_X + 1, MACHINE_Y, MACHINE_Z) == Blocks.lit_redstone_lamp);
            overworld.setBlockToAir(MACHINE_X + 1, MACHINE_Y, MACHINE_Z);
            machineWorld.setBlockToAir(eastX - 1, eastY, eastZ);
        } else {
            GameTestSupport.check("the east universal tunnel tile is present", false);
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
        GameTestSupport
            .check("the tunnel injects EU from its interior side", outsideSink.lastSide == ForgeDirection.SOUTH);
        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);

        TestEUSink insideSink = new TestEUSink(1000.0D, 2);
        machineWorld.setBlock(x, y, z + 1, ModBlocks.tunnel, 0, 3);
        machineWorld.setTileEntity(x, y, z + 1, insideSink);
        if (machineTile instanceof TileEntityMachine) {
            TileEntityMachine machineEntity = (TileEntityMachine) machineTile;
            GameTestSupport.check(
                "the machine face accepts an EU sink connection",
                machineEntity.acceptsEnergyFrom(machineEntity, ForgeDirection.NORTH));
            double machineLeftover = machineEntity.injectEnergy(ForgeDirection.NORTH, 300.0D, 128.0D);
            GameTestSupport.check(
                "EU inserted into the machine face reaches the inside sink",
                machineLeftover == 0.0D && insideSink.stored == 300.0D);
            GameTestSupport
                .check("the machine injects EU from its outer side", insideSink.lastSide == ForgeDirection.NORTH);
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

    private static void checkAE2DeviceChain(TileEntityTunnel tunnel) {
        if (!Reference.AE_AVAILABLE) {
            return;
        }

        net.minecraft.item.ItemBlock controllerItem = AEApi.instance()
            .definitions()
            .blocks()
            .controller()
            .maybeItemBlock()
            .orNull();
        net.minecraft.item.ItemBlock chestItem = AEApi.instance()
            .definitions()
            .blocks()
            .chest()
            .maybeItemBlock()
            .orNull();
        if (controllerItem == null || chestItem == null) {
            return;
        }

        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        overworld.setBlock(MACHINE_X, MACHINE_Y, MACHINE_Z - 1, controllerItem.field_150939_a, 0, 3);
        machineWorld.setBlock(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, chestItem.field_150939_a, 0, 3);

        TileEntity controllerTile = overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
        TileEntity chestTile = machineWorld.getTileEntity(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
        try {
            if (controllerTile != null) {
                controllerTile.getClass()
                    .getMethod("onReady")
                    .invoke(controllerTile);
            }
            if (chestTile != null) {
                chestTile.getClass()
                    .getMethod("onReady")
                    .invoke(chestTile);
            }
        } catch (Exception ignored) {}
        GameTestSupport.check("the AE2 controller tile was created", controllerTile instanceof IGridHost);
        GameTestSupport.check("the AE2 chest tile was created", chestTile instanceof IGridHost);
        if (controllerTile instanceof IGridHost && chestTile instanceof IGridHost) {
            IGridNode controllerNode = ((IGridHost) controllerTile).getGridNode(ForgeDirection.UNKNOWN);
            IGridNode chestNode = ((IGridHost) chestTile).getGridNode(ForgeDirection.UNKNOWN);
            GameTestSupport.check("the AE2 controller node exists", controllerNode != null);
            GameTestSupport.check("the AE2 chest node exists", chestNode != null);
            if (controllerNode != null && chestNode != null) {
                GameTestSupport.check(
                    "the AE2 controller and inside chest share a grid",
                    controllerNode.getGrid() != null && controllerNode.getGrid() == chestNode.getGrid());
            }
        }

        overworld.setBlockToAir(MACHINE_X, MACHINE_Y, MACHINE_Z - 1);
        machineWorld.setBlockToAir(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
    }

    private static void checkAE2CableConnection(TileEntityTunnel tunnel) {
        if (!Reference.AE_AVAILABLE) {
            return;
        }

        EntityPlayerMP player = new EntityPlayerMP(
            MinecraftServer.getServer(),
            machineWorld,
            new GameProfile(UUID.randomUUID(), "cm-gametest-ae-cable"),
            new ItemInWorldManager(machineWorld));
        player.dimension = ConfigurationHandler.dimensionId;
        player.setPosition(tunnel.xCoord + 0.5D, tunnel.yCoord, tunnel.zCoord + 1.5D);

        ItemStack cable = AEApi.instance()
            .definitions()
            .parts()
            .cableSmart()
            .stack(AEColor.Transparent, 1);
        GameTestSupport.check("the AE2 smart cable item is available", cable != null);
        if (cable == null) {
            return;
        }

        boolean placed = PartPlacement.placeItemPart(
            cable,
            player,
            machineWorld,
            tunnel.xCoord,
            tunnel.yCoord,
            tunnel.zCoord,
            ForgeDirection.SOUTH);
        GameTestSupport.check("the AE2 smart cable can attach beside the tunnel", placed);
        TileEntity cableTile = machineWorld.getTileEntity(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
        GameTestSupport.check("the AE2 cable tile was created", cableTile != null);
        IGridNode tunnelNode = tunnel.getGridNode(ForgeDirection.UNKNOWN);
        GameTestSupport.check(
            "the AE2 cable joins the tunnel grid node",
            tunnelNode != null && !tunnelNode.getConnections()
                .isEmpty());
        machineWorld.setBlockToAir(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
    }

    private static void checkAE2GridBridge(TileEntityTunnel tunnel) {
        if (!Reference.AE_AVAILABLE) {
            return;
        }

        WorldServer overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        TileEntity machineTile = overworld.getTileEntity(MACHINE_X, MACHINE_Y, MACHINE_Z);
        if (!(machineTile instanceof TileEntityMachine)) {
            GameTestSupport.check("the AE2 bridge has a machine tile", false);
            return;
        }

        TileEntityMachine machine = (TileEntityMachine) machineTile;
        IGridNode machineNode = machine.getGridNode(ForgeDirection.NORTH);
        IGridNode tunnelNode = tunnel.getGridNode(ForgeDirection.UNKNOWN);
        GameTestSupport.check("the AE2 machine node exists", machineNode != null);
        GameTestSupport.check("the AE2 tunnel node exists", tunnelNode != null);
        if (machineNode != null && tunnelNode != null) {
            GameTestSupport.check(
                "the AE2 machine and tunnel nodes join the same grid",
                machineNode.getGrid() != null && machineNode.getGrid() == tunnelNode.getGrid());
            IGridNode eastNode = machine.getGridNode(ForgeDirection.EAST);
            GameTestSupport.check(
                "all AE2 machine faces share one grid",
                eastNode != null && eastNode.getGrid() == machineNode.getGrid());
        }
    }

    private static void checkBotania(TileEntityTunnel tunnel) {
        if (!Reference.BOTANIA_AVAILABLE) {
            return;
        }
        try {
            Class.forName("org.dave.CompactMachines.gametest.BotaniaGameTests")
                .getMethod("check", TileEntityTunnel.class, WorldServer.class, int.class, int.class, int.class)
                .invoke(
                    null,
                    tunnel,
                    MinecraftServer.getServer()
                        .worldServerForDimension(0),
                    MACHINE_X,
                    MACHINE_Y,
                    MACHINE_Z);
        } catch (ReflectiveOperationException e) {
            GameTestSupport.check("the Botania game tests ran: " + e, false);
        }
    }

    private static void checkProjectRed(TileEntityTunnel tunnel) {
        if (!Reference.PR_AVAILABLE) {
            return;
        }
        try {
            Class.forName("org.dave.CompactMachines.gametest.ProjectRedGameTests")
                .getMethod("check", TileEntityTunnel.class, WorldServer.class, int.class, int.class, int.class)
                .invoke(
                    null,
                    tunnel,
                    MinecraftServer.getServer()
                        .worldServerForDimension(0),
                    MACHINE_X,
                    MACHINE_Y,
                    MACHINE_Z);
        } catch (ReflectiveOperationException e) {
            GameTestSupport.check("the ProjectRed game tests ran: " + e, false);
        }
    }

    private static void checkPneumaticCraft(TileEntityTunnel tunnel) {
        if (!Reference.PNEUMATICCRAFT_AVAILABLE) {
            return;
        }
        try {
            Class.forName("org.dave.CompactMachines.gametest.PneumaticCraftGameTests")
                .getMethod("check", TileEntityTunnel.class, WorldServer.class, int.class, int.class, int.class)
                .invoke(
                    null,
                    tunnel,
                    MinecraftServer.getServer()
                        .worldServerForDimension(0),
                    MACHINE_X,
                    MACHINE_Y,
                    MACHINE_Z);
        } catch (ReflectiveOperationException e) {
            GameTestSupport.check("the PneumaticCraft game tests ran: " + e, false);
        }
    }

    private static void checkThaumcraft(TileEntityTunnel tunnel) {
        if (!Reference.THAUMCRAFT_AVAILABLE) {
            return;
        }
        try {
            Class.forName("org.dave.CompactMachines.gametest.ThaumcraftGameTests")
                .getMethod("check", TileEntityTunnel.class, WorldServer.class, int.class, int.class, int.class)
                .invoke(
                    null,
                    tunnel,
                    MinecraftServer.getServer()
                        .worldServerForDimension(0),
                    MACHINE_X,
                    MACHINE_Y,
                    MACHINE_Z);
        } catch (ReflectiveOperationException e) {
            GameTestSupport.check("the Thaumcraft game tests ran: " + e, false);
        }
    }

    private static void checkMekanismGas(TileEntityTunnel tunnel) {
        if (!Reference.MEK_AVAILABLE) {
            return;
        }
        try {
            Class.forName("org.dave.CompactMachines.gametest.MekanismGameTests")
                .getMethod("check", TileEntityTunnel.class, WorldServer.class, int.class, int.class, int.class)
                .invoke(
                    null,
                    tunnel,
                    MinecraftServer.getServer()
                        .worldServerForDimension(0),
                    MACHINE_X,
                    MACHINE_Y,
                    MACHINE_Z);
        } catch (ReflectiveOperationException e) {
            GameTestSupport.check("the Mekanism game tests ran: " + e, false);
        }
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

    private static final class TestEUCable extends TileEntity {
    }

    private static final class TestEUSink extends TileEntity implements IEnergySink {

        private final double capacity;
        private final int tier;
        private double stored;
        private ForgeDirection lastSide;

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
            lastSide = from;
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
        private ForgeDirection lastSide;

        private TestEnergyHandler(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public boolean canConnectEnergy(ForgeDirection from) {
            return true;
        }

        @Override
        public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
            lastSide = from;
            int accepted = Math.min(maxReceive, capacity - stored);
            if (!simulate) {
                stored += accepted;
            }
            return accepted;
        }

        @Override
        public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
            lastSide = from;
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
        private ForgeDirection lastSide;

        private TestFluidHandler(int capacity) {
            tank = new FluidTank(capacity);
        }

        @Override
        public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
            lastSide = from;
            return tank.fill(resource, doFill);
        }

        @Override
        public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
            lastSide = from;
            return tank.drain(resource.amount, doDrain);
        }

        @Override
        public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
            lastSide = from;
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

    private static boolean placeTunnel(World world, int x, int y, int z, EntityPlayer player) {
        return ModItems.tunnel.onItemUse(new ItemStack(ModItems.tunnel), player, world, x, y, z, 0, 0.5F, 0.5F, 0.5F);
    }

    private static boolean removeTunnel(World world, int x, int y, int z, EntityPlayer player) {
        if (world.getBlock(x, y, z) != ModBlocks.tunnel) {
            return false;
        }
        ModBlocks.tunnel.onBlockClicked(world, x, y, z, player);
        return world.getBlock(x, y, z) != ModBlocks.tunnel;
    }

    private static final class TestInventory extends TileEntity implements IInventory, ISidedInventory {

        private final ItemStack[] stacks;
        private ForgeDirection lastSide;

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

        @Override
        public int[] getAccessibleSlotsFromSide(int side) {
            lastSide = ForgeDirection.getOrientation(side);
            int[] slots = new int[stacks.length];
            for (int i = 0; i < slots.length; i++) {
                slots[i] = i;
            }
            return slots;
        }

        @Override
        public boolean canInsertItem(int slot, ItemStack stack, int side) {
            lastSide = ForgeDirection.getOrientation(side);
            return true;
        }

        @Override
        public boolean canExtractItem(int slot, ItemStack stack, int side) {
            lastSide = ForgeDirection.getOrientation(side);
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
