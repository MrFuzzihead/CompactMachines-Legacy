package org.dave.CompactMachines.tileentity;

import java.util.HashMap;
import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.integration.AbstractHoppingStorage;
import org.dave.CompactMachines.integration.AbstractSharedStorage;
import org.dave.CompactMachines.integration.appeng.AESharedStorage;
import org.dave.CompactMachines.integration.appeng.CMGridBlock;
import org.dave.CompactMachines.integration.botania.BotaniaSharedStorage;
import org.dave.CompactMachines.integration.bundledredstone.BRSharedStorage;
import org.dave.CompactMachines.integration.fluid.FluidSharedStorage;
import org.dave.CompactMachines.integration.gas.GasSharedStorage;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.integration.opencomputers.OpenComputersSharedStorage;
import org.dave.CompactMachines.integration.pneumaticcraft.PneumaticCraftSharedStorage;
import org.dave.CompactMachines.integration.redstoneflux.FluxSharedStorage;
import org.dave.CompactMachines.integration.thaumcraft.ThaumcraftSharedStorage;
import org.dave.CompactMachines.machines.tools.ChunkLoadingTools;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Reference;

import appeng.api.movable.IMovableTile;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.util.AECableType;
import cofh.api.energy.IEnergyHandler;
import cpw.mods.fml.common.Optional;
import li.cil.oc.api.network.Node;
import li.cil.oc.api.network.SidedEnvironment;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;
import mekanism.api.gas.ITubeConnection;
import mrtjp.projectred.api.IBundledTile;
import mrtjp.projectred.api.ProjectRedAPI;
import pneumaticCraft.api.tileentity.IAirHandler;
import pneumaticCraft.api.tileentity.IManoMeasurable;
import pneumaticCraft.api.tileentity.ISidedPneumaticMachine;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import vazkii.botania.api.mana.IManaPool;

@Optional.InterfaceList({ @Optional.Interface(iface = "appeng.api.networking.IGridHost", modid = "appliedenergistics2"),
    @Optional.Interface(iface = "appeng.api.movable.IMovableTile", modid = "appliedenergistics2"),
    @Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = "ProjRed|Transmission"),
    @Optional.Interface(iface = "li.cil.oc.api.network.SidedEnvironment", modid = "OpenComputers"),
    @Optional.Interface(iface = "mekanism.api.gas.IGasHandler", modid = "Mekanism"),
    @Optional.Interface(iface = "mekanism.api.gas.ITubeConnection", modid = "Mekanism"),
    @Optional.Interface(iface = "vazkii.botania.api.mana.IManaPool", modid = "Botania"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IEssentiaTransport", modid = "Thaumcraft"),
    @Optional.Interface(iface = "pneumaticCraft.api.tileentity.ISidedPneumaticMachine", modid = "PneumaticCraft"),
    @Optional.Interface(iface = "pneumaticCraft.api.tileentity.IManoMeasurable", modid = "PneumaticCraft") })
public class TileEntityMachine extends TileEntityCM
    implements ISidedInventory, IFluidHandler, IGasHandler, ITubeConnection, IEnergyHandler, IGridHost, IMovableTile,
    IBundledTile, SidedEnvironment, IManaPool, IEssentiaTransport, ISidedPneumaticMachine, IManoMeasurable {

    public int coords = -1;
    public int[] _fluidid;
    public int[] _fluidamount;
    public int[] _gasid;
    public int[] _gasamount;
    public int[] _energy;
    public int[] _aspectid;
    public int[] _aspectamount;

    public int _mana = 0;
    public int meta = 0;

    public int entangledInstance;

    public boolean isUpgraded = false;

    public HashMap<Integer, CMGridBlock> gridBlocks;
    public HashMap<Integer, IGridNode> gridNodes;

    private boolean init;
    private Object[] airHandlers;
    private SharedStorageHandler cachedStorageHandler;
    private final MachineStorageFacade storageFacade = new MachineStorageFacade(this);

    public static final int INVENTORY_SIZE = 6;

    public TileEntityMachine() {
        super();
        // XXX: Should these be initialised to -1, as in TileEntityInterface
        _fluidid = new int[6];
        _fluidamount = new int[6];
        // These need to be initialised to -1 to avoid a crash when no
        // gas-providing mod is installed
        _gasid = new int[] { -1, -1, -1, -1, -1, -1 };
        _gasamount = new int[6];
        _energy = new int[6];
        _mana = 0;
        _aspectid = new int[] { -1, -1, -1, -1, -1, -1 };
        _aspectamount = new int[6];

        gridBlocks = new HashMap<Integer, CMGridBlock>();
        gridNodes = new HashMap<Integer, IGridNode>();

        airHandlers = new Object[6];
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        // Side directly determines the inventory
        return new int[] { side };
    }

    private SharedStorageHandler storageHandler() {
        if (worldObj == null) {
            return null;
        }

        if (cachedStorageHandler == null || cachedStorageHandler.client != worldObj.isRemote) {
            cachedStorageHandler = SharedStorageHandler.instance(worldObj.isRemote);
        }
        return cachedStorageHandler;
    }

    private AbstractSharedStorage getStorageForSide(int side, String type) {
        if (coords < 0 || side < 0 || side >= 6) {
            return null;
        }

        SharedStorageHandler handler = storageHandler();
        if (handler == null) {
            return null;
        }

        return handler.getStorage(coords, side, type);
    }

    public ItemSharedStorage getStorage(int side) {
        return (ItemSharedStorage) getStorageForSide(side, "item");
    }

    public FluidSharedStorage getStorageFluid(int side) {
        return (FluidSharedStorage) getStorageForSide(side, "liquid");
    }

    public GasSharedStorage getStorageGas(int side) {
        return (GasSharedStorage) getStorageForSide(side, "gas");
    }

    public FluxSharedStorage getStorageFlux(int side) {
        return (FluxSharedStorage) getStorageForSide(side, "flux");
    }

    public AESharedStorage getStorageAE(int side) {
        if (coords < 0 || side < 0 || side >= 6) {
            return null;
        }

        SharedStorageHandler handler = storageHandler();
        if (handler == null) {
            return null;
        }

        return (AESharedStorage) handler.getStorage(coords, side, entangledInstance, "appeng");
    }

    public BRSharedStorage getStorageBR(int side) {
        return (BRSharedStorage) getStorageForSide(side, "bundledRedstone");
    }

    public OpenComputersSharedStorage getStorageOC(int side) {
        return (OpenComputersSharedStorage) getStorageForSide(side, "OpenComputers");
    }

    public BotaniaSharedStorage getStorageBotania(int side) {
        if (coords < 0) {
            return null;
        }

        SharedStorageHandler handler = storageHandler();
        if (handler == null) {
            return null;
        }

        return (BotaniaSharedStorage) handler.getStorage(coords, 0, "botania");
    }

    public ThaumcraftSharedStorage getStorageThaumcraft(int side) {
        return (ThaumcraftSharedStorage) getStorageForSide(side, "thaumcraft");
    }

    public PneumaticCraftSharedStorage getStoragePneumaticCraft(int side) {
        return (PneumaticCraftSharedStorage) getStorageForSide(side, "PneumaticCraft");
    }

    @Override
    public void readFromNBT(NBTTagCompound nbtTagCompound) {
        super.readFromNBT(nbtTagCompound);

        coords = nbtTagCompound.hasKey("coords") ? nbtTagCompound.getInteger("coords") : -1;
        meta = nbtTagCompound.getInteger("meta");
        isUpgraded = nbtTagCompound.getBoolean("upgraded");
        entangledInstance = nbtTagCompound.getInteger("entangle-id");

        if (isUpgraded && worldObj != null && worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    protected void readSyncNBT(NBTTagCompound tag) {
        if (Reference.PNEUMATICCRAFT_AVAILABLE && tag.hasKey("AirHandlers")) {
            NBTTagList handlers = tag.getTagList("AirHandlers", Constants.NBT.TAG_LIST);
            for (int i = 0; i < handlers.tagCount(); i++) {
                NBTTagCompound sideTag = handlers.getCompoundTagAt(i);
                int side = sideTag.getInteger("dir");
                if (side < 0 || side >= airHandlers.length) {
                    continue;
                }
                Object handler = airHandlers[side];
                if (handler instanceof IAirHandler) {
                    ((IAirHandler) handler).readFromNBTI(sideTag);
                }
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbtTagCompound) {
        super.writeToNBT(nbtTagCompound);

        if (!nbtTagCompound.hasKey("meta")) {
            nbtTagCompound.setInteger("meta", meta);
        }

        nbtTagCompound.setInteger("coords", coords);
        nbtTagCompound.setBoolean("upgraded", isUpgraded);
        nbtTagCompound.setInteger("entangle-id", entangledInstance);
    }

    @Override
    protected void writeSyncNBT(NBTTagCompound tag) {
        if (Reference.PNEUMATICCRAFT_AVAILABLE) {
            NBTTagList tagList = new NBTTagList();
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                if (airHandlers[dir.ordinal()] != null) {
                    NBTTagCompound sideTag = new NBTTagCompound();
                    ((IAirHandler) airHandlers[dir.ordinal()]).writeToNBTI(sideTag);
                    sideTag.setInteger("dir", dir.ordinal());
                    tagList.appendTag(sideTag);
                }
            }
            if (tagList.tagCount() > 0) {
                tag.setTag("AirHandlers", tagList);
            }
        }
    }

    @Override
    public void validate() {
        super.validate();
        ensurePneumaticCraftHandlers();
    }

    private void ensurePneumaticCraftHandlers() {
        if (!Reference.PNEUMATICCRAFT_AVAILABLE || coords < 0) {
            return;
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (airHandlers[dir.ordinal()] == null) {
                PneumaticCraftSharedStorage storage = getStoragePneumaticCraft(dir.ordinal());
                if (storage != null) {
                    airHandlers[dir.ordinal()] = storage.createDummyAirHandler(this);
                }
            }
        }
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();

        if (worldObj.isRemote) {
            return;
        }

        if (ConfigurationHandler.chunkLoadingMode == 2) {
            ChunkLoadingTools.disableMachine(this);
        }

        deinitialize();
    }

    @Override
    public void invalidate() {
        super.invalidate();

        if (worldObj.isRemote) {
            return;
        }

        deinitialize();
    }

    public void deinitialize() {
        if (coords < 0) {
            airHandlers = new Object[6];
            return;
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            OpenComputersSharedStorage storageOC = getStorageOC(dir.ordinal());
            if (storageOC != null) {
                Node node = storageOC.getNode();
                if (node != null) {
                    node.remove();
                }
            }

            AESharedStorage storageAE = getStorageAE(dir.ordinal());
            if (storageAE != null) {
                storageAE.destroyMachineNode(entangledInstance);
            }

            PneumaticCraftSharedStorage storagePC = getStoragePneumaticCraft(dir.ordinal());
            if (storagePC != null) {
                storagePC.removeAirHandler(entangledInstance);
            }
        }

        CompactMachines.instance.entangleRegistry.removeMachineTile(this);
        airHandlers = new Object[6];
    }

    public void initialize() {
        ensurePneumaticCraftHandlers();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && coords >= 0) {
            onNeighborChange(worldObj, xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
        }

        if (worldObj.isRemote) {
            return;
        }

        entangledInstance = CompactMachines.instance.entangleRegistry.registerMachineTile(this);
        this.markDirty();

        if (ConfigurationHandler.chunkLoadingMode != 0 && !ChunkLoadingTools.isCoordChunkLoaded(this)) {
            ChunkLoadingTools.forceChunkLoad(this.coords);
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            OpenComputersSharedStorage storageOC = getStorageOC(dir.ordinal());
            if (storageOC != null) {
                Node node = storageOC.getNode();
                if (node != null && node.network() == null) {
                    li.cil.oc.api.Network.joinOrCreateNetwork(this);
                }
            }

            AESharedStorage storageAE = getStorageAE(dir.ordinal());
            if (storageAE != null) {
                getGridNode(dir);
            }
        }
    }

    @Override
    public void updateEntity() {
        super.updateEntity();

        if (!init && !isInvalid() && coords >= 0) {
            initialize();
            init = true;
        }

        if (Reference.PR_AVAILABLE) {
            updateIncomingSignals();
        }

        if (Reference.PNEUMATICCRAFT_AVAILABLE) {
            updateDummyAirHandlers();
        }

        if (!worldObj.isRemote) {
            SharedStorageHandler handler = storageHandler();
            if (handler == null) {
                return;
            }

            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity outside = worldObj
                    .getTileEntity(xCoord + dir.offsetX, yCoord + dir.offsetY, zCoord + dir.offsetZ);
                if (outside == null) {
                    continue;
                }

                for (AbstractSharedStorage storage : handler.getAllHoppingStorages(coords, dir.ordinal())) {
                    hopStorage(storage, outside);
                }
            }
        }
    }

    public ChunkCoordinates getChunkCoordinates() {
        int x = coords * ConfigurationHandler.cubeDistance;
        int y = 39;
        int z = 0;

        int size = (Reference.getBoxSize(meta) / 2);

        return new ChunkCoordinates(x + size, y + size, z + size);

    }

    private void hopStorage(AbstractSharedStorage storage, TileEntity outside) {
        if (storage == null || !(storage instanceof AbstractHoppingStorage)) {
            return;
        }

        AbstractHoppingStorage hoppingStorage = (AbstractHoppingStorage) storage;

        if (hoppingStorage.getHoppingMode() == 4 || (hoppingStorage.getHoppingMode() == 2
            || (hoppingStorage.getHoppingMode() == 3 && hoppingStorage.isAutoHoppingToInside() == false))) {
            hoppingStorage.hoppingTick(outside, true);
        }
    }

    private void updateDummyAirHandlers() {
        if (Reference.PNEUMATICCRAFT_AVAILABLE) {
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                if (airHandlers[dir.ordinal()] != null) {
                    ((IAirHandler) airHandlers[dir.ordinal()]).updateEntityI();
                }
            }
        }
    }

    @Override
    public int getSizeInventory() {
        return INVENTORY_SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slotIndex) {
        return storageFacade.getStackInSlot(slotIndex);
    }

    @Override
    public ItemStack decrStackSize(int slotIndex, int decreaseAmount) {
        return storageFacade.decrStackSize(slotIndex, decreaseAmount);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slotIndex) {
        return storageFacade.getStackInSlotOnClosing(slotIndex);
    }

    @Override
    public void setInventorySlotContents(int slotIndex, ItemStack itemStack) {
        storageFacade.setInventorySlotContents(slotIndex, itemStack);
    }

    @Override
    public String getInventoryName() {
        return this.hasCustomName() ? this.getCustomName() : Names.Containers.MACHINE;
    }

    @Override
    public boolean hasCustomInventoryName() {
        return this.hasCustomName();
    }

    @Override
    public int getInventoryStackLimit() {
        return storageFacade.getInventoryStackLimit();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return storageFacade.isUseableByPlayer(player);
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return storageFacade.isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canInsertItem(int slotIndex, ItemStack itemStack, int side) {
        return storageFacade.canInsertItem(slotIndex, itemStack);
    }

    @Override
    public boolean canExtractItem(int slotIndex, ItemStack itemStack, int side) {
        return storageFacade.canExtractItem(slotIndex, itemStack);
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return storageFacade.fill(from, resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return storageFacade.drain(from, maxDrain, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        return storageFacade.drain(from, resource, doDrain);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return storageFacade.canDrain(from, fluid);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return storageFacade.canFill(from, fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return storageFacade.getTankInfo(from);
    }

    public FluidStack getFluid(int side) {
        return storageFacade.getFluid(side);
    }

    public FluidStack getFluid(ForgeDirection from) {
        return storageFacade.getFluid(from);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public int receiveGas(ForgeDirection from, GasStack stack) {
        return storageFacade.receiveGas(from, stack, true);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        return storageFacade.receiveGas(from, stack, doTransfer);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public GasStack drawGas(ForgeDirection from, int amount) {
        return storageFacade.drawGas(from, amount, true);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
        return storageFacade.drawGas(from, amount, doTransfer);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public boolean canReceiveGas(ForgeDirection from, Gas type) {
        return storageFacade.canReceiveGas(from, type);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public boolean canDrawGas(ForgeDirection from, Gas type) {
        return storageFacade.canDrawGas(from, type);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public boolean canTubeConnect(ForgeDirection side) {
        return storageFacade.canTubeConnect();
    }

    @Optional.Method(modid = "Mekanism")
    public GasStack getGasContents(ForgeDirection from) {
        return storageFacade.getGasContents(from);
    }

    @Override
    public boolean canConnectEnergy(ForgeDirection from) {
        return storageFacade.canConnectEnergy();
    }

    @Override
    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        return storageFacade.receiveEnergy(from, maxReceive, simulate);
    }

    @Override
    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        return storageFacade.extractEnergy(from, maxExtract, simulate);
    }

    @Override
    public int getEnergyStored(ForgeDirection from) {
        return storageFacade.getEnergyStored(from);
    }

    @Override
    public int getMaxEnergyStored(ForgeDirection from) {
        return storageFacade.getMaxEnergyStored(from);
    }

    public CMGridBlock getGridBlock(ForgeDirection dir) {
        CMGridBlock gridBlock = gridBlocks.get(dir.ordinal());
        if (gridBlock == null) {
            gridBlock = new CMGridBlock(this);
            gridBlocks.put(dir.ordinal(), gridBlock);
        }

        return gridBlock;
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public IGridNode getGridNode(ForgeDirection dir) {
        if (coords < 0) {
            return null;
        }

        if (worldObj.isRemote) {
            return null;
        }

        if (!ConfigurationHandler.enableIntegrationAE2) {
            return null;
        }

        IGridNode gridNode = gridNodes.get(dir.ordinal());

        if (gridNode == null) {
            AESharedStorage storage = getStorageAE(dir.ordinal());
            if (storage == null) {
                return null;
            }
            gridNode = storage.getMachineNode(getGridBlock(dir), entangledInstance);
            gridNodes.put(dir.ordinal(), gridNode);
        }

        return gridNode;
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public AECableType getCableConnectionType(ForgeDirection dir) {
        return AECableType.DENSE;
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public void securityBreak() {}

    public ItemStack getItemDrop() {
        ItemStack stack = new ItemStack(ModBlocks.machine, 1, meta);

        if (isUpgraded) {
            if (stack.stackTagCompound == null) {
                stack.stackTagCompound = new NBTTagCompound();
            }
            // LogHelper.info("Dropping item stack with coords: " + coords);
            stack.stackTagCompound.setInteger("coords", coords);
        }

        if (hasCustomName()) {
            stack.setStackDisplayName(getCustomName());
        }

        return stack;
    }

    public void dropAsItem() {
        ItemStack stack = getItemDrop();

        EntityItem entityitem = new EntityItem(this.getWorldObj(), this.xCoord, this.yCoord + 0.5F, this.zCoord, stack);

        entityitem.lifespan = 1200;
        entityitem.delayBeforeCanPickup = 10;

        float f3 = 0.05F;
        entityitem.motionX = (float) worldObj.rand.nextGaussian() * f3;
        entityitem.motionY = (float) worldObj.rand.nextGaussian() * f3 + 0.2F;
        entityitem.motionZ = (float) worldObj.rand.nextGaussian() * f3;
        this.getWorldObj()
            .spawnEntityInWorld(entityitem);
    }

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public boolean prepareToMove() {
        if (isUpgraded) {
            return true;
        }
        return false;
    }

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public void doneMoving() {}

    @Optional.Method(modid = "ProjRed|Transmission")
    private void updateIncomingSignals() {
        if (!ConfigurationHandler.enableIntegrationProjectRed || coords < 0 || worldObj == null || worldObj.isRemote) {
            return;
        }

        boolean needsNotify = false;
        boolean haveChanges = false;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            BRSharedStorage br = getStorageBR(dir.ordinal());
            if (br == null) {
                continue;
            }

            boolean storageChanged = false;
            if (br.machineNeedsNotify) {
                // LogHelper.info("Signal into one of the interfaces changed: " + dir);
                needsNotify = true;
                br.machineNeedsNotify = false;
                storageChanged = true;
            }
            byte[] previous = br.machineBundledSignal;
            byte[] current = ProjectRedAPI.transmissionAPI
                .getBundledInput(worldObj, xCoord, yCoord, zCoord, dir.ordinal());

            if (current != null) {
                for (int i = 0; i < current.length; i++) {
                    if (previous[i] != current[i]) {
                        haveChanges = true;
                        storageChanged = true;
                        previous[i] = current[i];
                    }
                }
            }

            // Do not dirty the shared storage every tick while the signal is unchanged.
            if (storageChanged) {
                br.setDirty();
            }
        }

        if (haveChanges) {
            WorldServer machineWorld = MinecraftServer.getServer()
                .worldServerForDimension(ConfigurationHandler.dimensionId);
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                Vec3 pos = CubeTools.getInterfacePosition(this.coords, this.meta, dir);

                machineWorld
                    .notifyBlockChange((int) pos.xCoord, (int) pos.yCoord, (int) pos.zCoord, ModBlocks.interfaceblock);

            }
        }

        if (needsNotify || haveChanges) {
            worldObj.notifyBlockChange(xCoord, yCoord, zCoord, blockType);
        }
    }

    @Override
    @Optional.Method(modid = "ProjRed|Transmission")
    public byte[] getBundledSignal(int dir) {
        if (!ConfigurationHandler.enableIntegrationProjectRed || coords < 0 || dir < 0 || dir >= 6) {
            return null;
        }

        BRSharedStorage storage = getStorageBR(dir);
        if (storage == null) {
            return null;
        }
        byte[] current = storage.interfaceBundledSignal;

        if (current == null) {
            return null;
        }

        byte[] result = new byte[current.length];
        for (int i = 0; i < current.length; i++) {
            // Machine-Output = Interface-Input unless Interface-Output is made by us
            int a = current[i] & 255;
            int b = storage.interfaceOutputtedSignal[i] & 255;
            int c = a;
            if (b > 0) {
                continue;
            }

            result[i] = (byte) c;
        }

        if (!java.util.Arrays.equals(storage.machineOutputtedSignal, result)) {
            storage.machineOutputtedSignal = result;
            storage.setDirty();
        }

        // LogHelper.info("Machine outputting to " + ForgeDirection.getOrientation(dir) + ": " + getByteString(result));

        return result;
    }

    @Override
    @Optional.Method(modid = "ProjRed|Transmission")
    public boolean canConnectBundled(int side) {
        return coords >= 0 && side >= 0 && side < 6 && ConfigurationHandler.enableIntegrationProjectRed;
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public Node sidedNode(ForgeDirection side) {
        if (worldObj.isRemote || coords < 0) {
            return null;
        }

        if (!ConfigurationHandler.enableIntegrationOpenComputers) {
            return null;
        }

        OpenComputersSharedStorage storage = getStorageOC(side.ordinal());
        return storage == null ? null : storage.getNode();
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public boolean canConnect(ForgeDirection side) {
        return coords >= 0 && ConfigurationHandler.enableIntegrationOpenComputers;
    }

    @Override
    @Optional.Method(modid = "Botania")
    public boolean isFull() {
        BotaniaSharedStorage storage = getStorageBotania(0);
        return storage == null || storage.isFull();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public void recieveMana(int mana) {
        BotaniaSharedStorage storage = getStorageBotania(0);
        if (storage != null) {
            storage.recieveMana(mana);
        }
    }

    @Override
    @Optional.Method(modid = "Botania")
    public boolean canRecieveManaFromBursts() {
        BotaniaSharedStorage storage = getStorageBotania(0);
        return storage != null && storage.canRecieveManaFromBursts();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public int getCurrentMana() {
        BotaniaSharedStorage storage = getStorageBotania(0);
        return storage == null ? 0 : storage.getCurrentMana();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public boolean isOutputtingPower() {
        BotaniaSharedStorage storage = getStorageBotania(0);
        return storage != null && storage.isOutputtingPower();
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean isConnectable(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return false;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage != null && storage.isConnectable(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canInputFrom(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return false;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage != null && storage.canInputFrom(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canOutputTo(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return false;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage != null && storage.canOutputTo(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(Aspect aspect, int amount) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public Aspect getSuctionType(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return null;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage == null ? null : storage.getSuctionType(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getSuctionAmount(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return 0;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage == null ? 0 : storage.getSuctionAmount(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return 0;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage == null ? 0 : storage.takeEssentia(aspect, amount, face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return 0;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage == null ? 0 : storage.addEssentia(aspect, amount, face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public Aspect getEssentiaType(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return null;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage == null ? null : storage.getEssentiaType(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getEssentiaAmount(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return 0;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(face.ordinal());
        return storage == null ? 0 : storage.getEssentiaAmount(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getMinimumSuction() {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return Integer.MAX_VALUE;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(0);
        return storage == null ? Integer.MAX_VALUE : storage.getMinimumSuction();
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean renderExtendedTube() {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || coords < 0) {
            return false;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft(0);
        return storage != null && storage.renderExtendedTube();
    }

    @Override
    @Optional.Method(modid = "PneumaticCraft")
    public IAirHandler getAirHandler(ForgeDirection side) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft || coords < 0 || side == null) {
            return null;
        }

        int index = side.ordinal();
        if (index < 0 || index >= airHandlers.length) {
            return null;
        }

        return (IAirHandler) airHandlers[index];
    }

    @Override
    @Optional.Method(modid = "PneumaticCraft")
    public void printManometerMessage(EntityPlayer player, List<String> curInfo) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft) {
            return;
        }
        if (Reference.PNEUMATICCRAFT_AVAILABLE && coords >= 0 && worldObj != null) {
            curInfo.add(EnumChatFormatting.GREEN + "Pressures:");
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                PneumaticCraftSharedStorage storage = getStoragePneumaticCraft(dir.ordinal());
                if (storage == null || storage.getInterfaceAirHandler() == null) {
                    continue;
                }

                curInfo.add(
                    EnumChatFormatting.GREEN + "Current pressure ("
                        + dir.name()
                        + "): "
                        + roundNumberTo(
                            storage.getInterfaceAirHandler()
                                .getPressure(ForgeDirection.UNKNOWN),
                            1)
                        + " bar.");
            }
        }
    }

    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft || coords < 0 || worldObj == null) {
            return;
        }
        if (Reference.PNEUMATICCRAFT_AVAILABLE) {
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                if (airHandlers[dir.ordinal()] != null) {
                    ((IAirHandler) airHandlers[dir.ordinal()]).onNeighborChange();
                }

                PneumaticCraftSharedStorage storage = getStoragePneumaticCraft(dir.ordinal());
                if (storage != null) {
                    int targetX = xCoord + dir.offsetX;
                    int targetY = yCoord + dir.offsetY;
                    int targetZ = zCoord + dir.offsetZ;
                    storage.connectAirHandler(entangledInstance, worldObj.getTileEntity(targetX, targetY, targetZ));
                }
            }
        }
    }

    private static String roundNumberTo(double value, int decimals) {
        double ret = roundNumberToDouble(value, decimals);
        if (decimals == 0) {
            return "" + (int) ret;
        } else {
            return "" + ret;
        }
    }

    private static double roundNumberToDouble(double value, int decimals) {
        return Math.round(value * Math.pow(10, decimals)) / Math.pow(10, decimals);
    }
}
