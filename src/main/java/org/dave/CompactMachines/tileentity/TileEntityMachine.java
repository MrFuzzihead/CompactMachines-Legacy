package org.dave.CompactMachines.tileentity;

import java.util.HashMap;
import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.api.IRemoteBlockProvider;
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
import org.dave.CompactMachines.integration.ic2.EUStorageAccess;
import org.dave.CompactMachines.integration.ic2.IC2EnergyHelper;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.integration.opencomputers.OpenComputersSharedStorage;
import org.dave.CompactMachines.integration.pneumaticcraft.PneumaticCraftSharedStorage;
import org.dave.CompactMachines.integration.redstoneflux.FluxStorageAccess;
import org.dave.CompactMachines.integration.thaumcraft.ThaumcraftSharedStorage;
import org.dave.CompactMachines.machines.tools.ChunkLoadingTools;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Reference;

import appeng.api.movable.IMovableTile;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.util.AECableType;
import cofh.api.energy.IEnergyHandler;
import cpw.mods.fml.common.Optional;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;
import li.cil.oc.api.network.Node;
import li.cil.oc.api.network.SidedEnvironment;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;
import mekanism.api.gas.ITubeConnection;
import mrtjp.projectred.api.IBundledTile;
import pneumaticCraft.api.tileentity.IAirHandler;
import pneumaticCraft.api.tileentity.IManoMeasurable;
import pneumaticCraft.api.tileentity.ISidedPneumaticMachine;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import vazkii.botania.api.mana.IManaPool;

@Optional.InterfaceList({ @Optional.Interface(iface = "appeng.api.networking.IGridHost", modid = "appliedenergistics2"),
    @Optional.Interface(iface = "appeng.api.movable.IMovableTile", modid = "appliedenergistics2"),
    @Optional.Interface(iface = "cofh.api.energy.IEnergyHandler", modid = "CoFHCore"),
    @Optional.Interface(iface = "ic2.api.energy.tile.IEnergySink", modid = "IC2"),
    @Optional.Interface(iface = "ic2.api.energy.tile.IEnergySource", modid = "IC2"),
    @Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = "ProjRed|Transmission"),
    @Optional.Interface(iface = "li.cil.oc.api.network.SidedEnvironment", modid = "OpenComputers"),
    @Optional.Interface(iface = "mekanism.api.gas.IGasHandler", modid = "Mekanism"),
    @Optional.Interface(iface = "mekanism.api.gas.ITubeConnection", modid = "Mekanism"),
    @Optional.Interface(iface = "vazkii.botania.api.mana.IManaPool", modid = "Botania"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IEssentiaTransport", modid = "Thaumcraft"),
    @Optional.Interface(iface = "pneumaticCraft.api.tileentity.ISidedPneumaticMachine", modid = "PneumaticCraft"),
    @Optional.Interface(iface = "pneumaticCraft.api.tileentity.IManoMeasurable", modid = "PneumaticCraft") })
public class TileEntityMachine extends TileEntityCM implements ISidedInventory, IFluidHandler, IGasHandler,
    ITubeConnection, IEnergyHandler, IGridHost, IMovableTile, IBundledTile, SidedEnvironment, IManaPool,
    IEssentiaTransport, ISidedPneumaticMachine, IManoMeasurable, IRemoteBlockProvider, IEnergySink, IEnergySource {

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
    private boolean ic2Loaded;

    public boolean isUpgraded = false;

    public HashMap<Integer, CMGridBlock> gridBlocks;
    public HashMap<Integer, IGridNode> gridNodes;

    private boolean init;
    private SharedStorageHandler cachedStorageHandler;
    private final MachineIntegrationDelegate integrations = new MachineIntegrationDelegate(this);
    private final MachineStorageFacade storageFacade = new MachineStorageFacade(this);
    private final MachineItemProxy itemProxy = new MachineItemProxy(this);
    private final MachineFluidProxy fluidProxy = new MachineFluidProxy(this);
    private final MachineEnergyProxy energyProxy = new MachineEnergyProxy(this);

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

    }

    @Override
    public ChunkCoordinates getConnectedBlockPosition(ForgeDirection side) {
        if (coords < 0 || side == null || side == ForgeDirection.UNKNOWN) {
            return null;
        }

        Vec3 position = org.dave.CompactMachines.machines.tools.CubeTools.getInterfacePosition(coords, meta, side);
        return new ChunkCoordinates(
            (int) Math.floor(position.xCoord),
            (int) Math.floor(position.yCoord),
            (int) Math.floor(position.zCoord));
    }

    @Override
    public int getConnectedDimensionId(ForgeDirection side) {
        return getConnectedBlockPosition(side) == null ? 0 : ConfigurationHandler.dimensionId;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return itemProxy.getAccessibleSlotsFromSide(side);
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

    public FluxStorageAccess getStorageFlux(int side) {
        AbstractSharedStorage storage = getStorageForSide(side, "flux");
        return storage instanceof FluxStorageAccess ? (FluxStorageAccess) storage : null;
    }

    public EUStorageAccess getStorageEU(int side) {
        AbstractSharedStorage storage = getStorageForSide(side, "eu");
        return storage instanceof EUStorageAccess ? (EUStorageAccess) storage : null;
    }

    @Override
    public boolean acceptsEnergyFrom(net.minecraft.tileentity.TileEntity emitter, ForgeDirection direction) {
        return Reference.IC2_AVAILABLE && IC2EnergyHelper.canAccept(getStorageEU(direction.ordinal()), false);
    }

    @Override
    public double getDemandedEnergy() {
        double demanded = 0.0D;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            EUStorageAccess storage = getStorageEU(direction.ordinal());
            if (IC2EnergyHelper.canAccept(storage, false)) {
                demanded += storage.getEUCapacity() - storage.getEUStored();
            }
        }
        return demanded;
    }

    @Override
    public int getSinkTier() {
        return IC2EnergyHelper.tier();
    }

    @Override
    public double injectEnergy(ForgeDirection from, double amount, double voltage) {
        EUStorageAccess storage = getStorageEU(from.ordinal());
        double accepted = IC2EnergyHelper.receive(storage, amount, false, false);
        return amount - accepted;
    }

    @Override
    public boolean emitsEnergyTo(net.minecraft.tileentity.TileEntity receiver, ForgeDirection direction) {
        return Reference.IC2_AVAILABLE && IC2EnergyHelper.canEmit(getStorageEU(direction.ordinal()), false);
    }

    @Override
    public double getOfferedEnergy() {
        double offered = 0.0D;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            EUStorageAccess storage = getStorageEU(direction.ordinal());
            if (IC2EnergyHelper.canEmit(storage, false)) {
                offered += storage.getEUStored();
            }
        }
        return offered;
    }

    @Override
    public void drawEnergy(double amount) {
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            EUStorageAccess storage = getStorageEU(direction.ordinal());
            if (IC2EnergyHelper.canEmit(storage, false)) {
                amount -= storage.extractEU(amount, false);
                if (amount <= 0.0D) {
                    return;
                }
            }
        }
    }

    @Override
    public int getSourceTier() {
        return IC2EnergyHelper.tier();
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
        integrations.readSyncNBT(tag);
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
        integrations.writeSyncNBT(tag);
    }

    @Override
    public void validate() {
        super.validate();
        integrations.validate();
        if (Reference.IC2_AVAILABLE && !worldObj.isRemote && !ic2Loaded) {
            IC2EnergyHelper.load(this);
            ic2Loaded = true;
        }
    }

    private void unloadIC2() {
        if (ic2Loaded && Reference.IC2_AVAILABLE) {
            IC2EnergyHelper.unload(this);
            ic2Loaded = false;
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

        unloadIC2();
        deinitialize();
    }

    @Override
    public void invalidate() {
        super.invalidate();

        if (worldObj.isRemote) {
            return;
        }

        unloadIC2();
        deinitialize();
    }

    public void deinitialize() {
        integrations.deinitialize();
        CompactMachines.instance.entangleRegistry.removeMachineTile(this);
    }

    public void initialize() {
        if (worldObj.isRemote) {
            integrations.initialize();
            return;
        }

        entangledInstance = CompactMachines.instance.entangleRegistry.registerMachineTile(this);
        this.markDirty();

        if (ConfigurationHandler.chunkLoadingMode != 0 && !ChunkLoadingTools.isCoordChunkLoaded(this)) {
            ChunkLoadingTools.forceChunkLoad(this.coords);
        }

        integrations.initialize();
    }

    public void updateEntity() {
        super.updateEntity();

        if (!init && !isInvalid() && coords >= 0) {
            initialize();
            init = true;
        }

        if (Reference.PR_AVAILABLE) {
            integrations.updateIncomingSignals();
        }

        if (Reference.PNEUMATICCRAFT_AVAILABLE) {
            integrations.updateDummyAirHandlers();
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
        ChunkCoordinates origin = org.dave.CompactMachines.machines.tools.CubeTools.getRoomOrigin(coords);
        int size = (Reference.getBoxSize(meta) / 2);

        return new ChunkCoordinates(origin.posX + size, origin.posY - 1 + size, origin.posZ + size);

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

    @Override
    public int getSizeInventory() {
        return itemProxy.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int slotIndex) {
        return itemProxy.getStackInSlot(slotIndex);
    }

    @Override
    public ItemStack decrStackSize(int slotIndex, int decreaseAmount) {
        return itemProxy.decrStackSize(slotIndex, decreaseAmount);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slotIndex) {
        return itemProxy.getStackInSlotOnClosing(slotIndex);
    }

    @Override
    public void setInventorySlotContents(int slotIndex, ItemStack itemStack) {
        itemProxy.setInventorySlotContents(slotIndex, itemStack);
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
        return itemProxy.getInventoryStackLimit();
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
        return itemProxy.isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canInsertItem(int slotIndex, ItemStack itemStack, int side) {
        return itemProxy.canInsertItem(slotIndex, itemStack, side);
    }

    @Override
    public boolean canExtractItem(int slotIndex, ItemStack itemStack, int side) {
        return itemProxy.canExtractItem(slotIndex, itemStack, side);
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return fluidProxy.fill(from, resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return fluidProxy.drain(from, maxDrain, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        return fluidProxy.drain(from, resource, doDrain);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return fluidProxy.canDrain(from, fluid);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return fluidProxy.canFill(from, fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return fluidProxy.getTankInfo(from);
    }

    public FluidStack getFluid(int side) {
        return fluidProxy.getFluid(ForgeDirection.getOrientation(side));
    }

    public FluidStack getFluid(ForgeDirection from) {
        return fluidProxy.getFluid(from);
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
        return energyProxy.canConnectEnergy(from);
    }

    @Override
    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        return energyProxy.receiveEnergy(from, maxReceive, simulate);
    }

    @Override
    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        return energyProxy.extractEnergy(from, maxExtract, simulate);
    }

    @Override
    public int getEnergyStored(ForgeDirection from) {
        return energyProxy.getEnergyStored(from);
    }

    @Override
    public int getMaxEnergyStored(ForgeDirection from) {
        return energyProxy.getMaxEnergyStored(from);
    }

    public CMGridBlock getGridBlock(ForgeDirection dir) {
        return integrations.getGridBlock(dir);
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public IGridNode getGridNode(ForgeDirection dir) {
        return integrations.getGridNode(dir);
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public AECableType getCableConnectionType(ForgeDirection dir) {
        return integrations.getCableConnectionType(dir);
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public void securityBreak() {
        integrations.securityBreak();
    }

    public ItemStack getItemDrop() {
        int safeMeta = meta < 0 || meta >= 6 ? 0 : meta;
        ItemStack stack = new ItemStack(ModBlocks.machine, 1, safeMeta);

        if (isUpgraded) {
            if (stack.stackTagCompound == null) {
                stack.stackTagCompound = new NBTTagCompound();
            }
            // LogHelper.info("Dropping item stack with coords: " + coords);
            stack.stackTagCompound.setInteger("coords", coords);
            stack.stackTagCompound.setBoolean("upgraded", true);
        } else if (!ConfigurationHandler.allowPickupEmptyMachines) {
            if (stack.stackTagCompound == null) {
                stack.stackTagCompound = new NBTTagCompound();
            }
            stack.stackTagCompound.setInteger("coords", -1);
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
        return integrations.prepareToMove();
    }

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public void doneMoving() {
        integrations.doneMoving();
    }

    @Override
    @Optional.Method(modid = "ProjRed|Transmission")
    public byte[] getBundledSignal(int dir) {
        return integrations.getBundledSignal(dir);
    }

    @Override
    @Optional.Method(modid = "ProjRed|Transmission")
    public boolean canConnectBundled(int side) {
        return integrations.canConnectBundled(side);
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public Node sidedNode(ForgeDirection side) {
        return integrations.sidedNode(side);
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public boolean canConnect(ForgeDirection side) {
        return integrations.canConnect(side);
    }

    @Override
    @Optional.Method(modid = "Botania")
    public boolean isFull() {
        return integrations.isFull();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public void recieveMana(int mana) {
        integrations.recieveMana(mana);
    }

    @Override
    @Optional.Method(modid = "Botania")
    public boolean canRecieveManaFromBursts() {
        return integrations.canRecieveManaFromBursts();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public int getCurrentMana() {
        return integrations.getCurrentMana();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public boolean isOutputtingPower() {
        return integrations.isOutputtingPower();
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean isConnectable(ForgeDirection face) {
        return integrations.isConnectable(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canInputFrom(ForgeDirection face) {
        return integrations.canInputFrom(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canOutputTo(ForgeDirection face) {
        return integrations.canOutputTo(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(Aspect aspect, int amount) {
        integrations.setSuction(aspect, amount);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public Aspect getSuctionType(ForgeDirection face) {
        return integrations.getSuctionType(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getSuctionAmount(ForgeDirection face) {
        return integrations.getSuctionAmount(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
        return integrations.takeEssentia(aspect, amount, face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
        return integrations.addEssentia(aspect, amount, face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public Aspect getEssentiaType(ForgeDirection face) {
        return integrations.getEssentiaType(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getEssentiaAmount(ForgeDirection face) {
        return integrations.getEssentiaAmount(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getMinimumSuction() {
        return integrations.getMinimumSuction();
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean renderExtendedTube() {
        return integrations.renderExtendedTube();
    }

    @Override
    @Optional.Method(modid = "PneumaticCraft")
    public IAirHandler getAirHandler(ForgeDirection side) {
        return integrations.getAirHandler(side);
    }

    @Override
    @Optional.Method(modid = "PneumaticCraft")
    public void printManometerMessage(EntityPlayer player, List<String> curInfo) {
        integrations.printManometerMessage(player, curInfo);
    }

    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        integrations.onNeighborChange(world, x, y, z, tileX, tileY, tileZ);
    }
}
