package org.dave.CompactMachines.tileentity;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.dave.CompactMachines.handler.SharedStorageHandler;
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
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Reference;

import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.util.AECableType;
import cofh.api.energy.IEnergyHandler;
import cpw.mods.fml.common.Optional;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;
import li.cil.oc.api.network.Environment;
import li.cil.oc.api.network.Message;
import li.cil.oc.api.network.Node;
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
    @Optional.Interface(iface = "cofh.api.energy.IEnergyHandler", modid = "CoFHCore"),
    @Optional.Interface(iface = "ic2.api.energy.tile.IEnergySink", modid = "IC2"),
    @Optional.Interface(iface = "ic2.api.energy.tile.IEnergySource", modid = "IC2"),
    @Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = "ProjRed|Transmission"),
    @Optional.Interface(iface = "li.cil.oc.api.network.Environment", modid = "OpenComputers"),
    @Optional.Interface(iface = "mekanism.api.gas.IGasHandler", modid = "Mekanism"),
    @Optional.Interface(iface = "mekanism.api.gas.ITubeConnection", modid = "Mekanism"),
    @Optional.Interface(iface = "vazkii.botania.api.mana.IManaPool", modid = "Botania"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IEssentiaTransport", modid = "Thaumcraft"),
    @Optional.Interface(iface = "pneumaticCraft.api.tileentity.ISidedPneumaticMachine", modid = "PneumaticCraft"),
    @Optional.Interface(iface = "pneumaticCraft.api.tileentity.IManoMeasurable", modid = "PneumaticCraft") })
public class TileEntityInterface extends TileEntityCM
    implements IInventory, IFluidHandler, IGasHandler, ITubeConnection, IEnergyHandler, IGridHost, IBundledTile,
    Environment, IManaPool, IEssentiaTransport, ISidedPneumaticMachine, IManoMeasurable, IEnergySink, IEnergySource {

    public CMGridBlock gridBlock;

    public int coords;
    public int side;

    public int _fluidid;
    public int _fluidamount;
    public int _gasid;
    public int _gasamount;
    public int _energy;
    public int _mana;
    public int _hoppingmode;
    public int _aspectid;
    public int _aspectamount;

    private SharedStorageHandler cachedStorageHandler;
    private final InterfaceStorageFacade storageFacade = new InterfaceStorageFacade(this);
    private final InterfaceIntegrationDelegate integrations = new InterfaceIntegrationDelegate(this);
    private boolean ic2Loaded;

    public TileEntityInterface() {
        super();
        coords = -1;
        side = -1;
        _fluidid = -1;
        _fluidamount = 0;
        _gasid = -1;
        _gasamount = 0;
        _energy = 0;
        _mana = 0;
        _aspectid = -1;
        _aspectamount = 0;
    }

    boolean hasRoom() {
        return coords >= 0 && side >= 0 && side < 6 && worldObj != null;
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

    private AbstractSharedStorage getStorageForSide(String type) {
        if (!hasRoom()) {
            return null;
        }

        SharedStorageHandler handler = storageHandler();
        return handler == null ? null : handler.getStorage(coords, side, type);
    }

    public ItemSharedStorage getStorageItem() {
        return (ItemSharedStorage) getStorageForSide("item");
    }

    public FluidSharedStorage getStorageFluid() {
        return (FluidSharedStorage) getStorageForSide("liquid");
    }

    public GasSharedStorage getStorageGas() {
        return (GasSharedStorage) getStorageForSide("gas");
    }

    public FluxStorageAccess getStorageFlux() {
        AbstractSharedStorage storage = getStorageForSide("flux");
        return storage instanceof FluxStorageAccess ? (FluxStorageAccess) storage : null;
    }

    public EUStorageAccess getStorageEU() {
        AbstractSharedStorage storage = getStorageForSide("eu");
        return storage instanceof EUStorageAccess ? (EUStorageAccess) storage : null;
    }

    public AESharedStorage getStorageAE() {
        return (AESharedStorage) getStorageForSide("appeng");
    }

    public BRSharedStorage getStorageBR() {
        return (BRSharedStorage) getStorageForSide("bundledRedstone");
    }

    public OpenComputersSharedStorage getStorageOC() {
        return (OpenComputersSharedStorage) getStorageForSide("OpenComputers");
    }

    public BotaniaSharedStorage getStorageBotania() {
        if (!hasRoom()) {
            return null;
        }

        SharedStorageHandler handler = storageHandler();
        return handler == null ? null : (BotaniaSharedStorage) handler.getStorage(coords, 0, "botania");
    }

    public ThaumcraftSharedStorage getStorageThaumcraft() {
        return (ThaumcraftSharedStorage) getStorageForSide("thaumcraft");
    }

    public PneumaticCraftSharedStorage getStoragePneumaticCraft() {
        return (PneumaticCraftSharedStorage) getStorageForSide("PneumaticCraft");
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        unloadIC2();
        deinitialize();
    }

    @Override
    public void invalidate() {
        super.invalidate();
        unloadIC2();
        deinitialize();
    }

    public void deinitialize() {
        integrations.deinitialize();
    }

    @Override
    public void validate() {
        super.validate();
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

    public void setSide(int side) {
        this.side = side;
        markDirty();
    }

    public void setCoords(int coords) {
        this.coords = coords;
        markDirty();
    }

    public void setCoordSide(int coords, int side) {
        this.coords = coords;
        this.side = side;
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        side = tag.hasKey("side") ? tag.getInteger("side") : -1;
        coords = tag.hasKey("coords") ? tag.getInteger("coords") : -1;
    }

    @Override
    protected void readSyncNBT(NBTTagCompound tag) {
        integrations.readSyncNBT(tag);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("side", side);
        tag.setInteger("coords", coords);
    }

    @Override
    protected void writeSyncNBT(NBTTagCompound tag) {
        integrations.writeSyncNBT(tag);
    }

    @Override
    public void updateEntity() {
        super.updateEntity();

        if (!hasRoom()) {
            return;
        }

        integrations.update();

        if (worldObj.isRemote) {
            return;
        }

        integrations.updateServer();

        ForgeDirection dir = ForgeDirection.getOrientation(side)
            .getOpposite();
        TileEntity tileEntityInside = worldObj
            .getTileEntity(xCoord + dir.offsetX, yCoord + dir.offsetY, zCoord + dir.offsetZ);

        if (tileEntityInside != null) {
            SharedStorageHandler handler = storageHandler();
            if (handler != null) {
                for (AbstractSharedStorage storage : handler.getAllHoppingStorages(coords, side)) {
                    if (storage instanceof AbstractHoppingStorage && isHoppingEnabled(storage)) {
                        hopStorage((AbstractHoppingStorage) storage, tileEntityInside);
                    }
                }
            }
        }
    }

    protected boolean isHoppingEnabled(AbstractSharedStorage storage) {
        return true;
    }

    private void hopStorage(AbstractHoppingStorage storage, TileEntity tileEntityInside) {
        if (storage != null && (storage.getHoppingMode() == 4 || (storage.getHoppingMode() == 1
            || storage.getHoppingMode() == 3 && storage.isAutoHoppingToInside() == true))) {
            storage.hopToTileEntity(tileEntityInside, false);
        }
    }

    @Override
    public int getSizeInventory() {
        return storageFacade.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return storageFacade.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        return storageFacade.decrStackSize(slot, amount);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return storageFacade.getStackInSlotOnClosing(slot);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        storageFacade.setInventorySlotContents(slot, stack);
    }

    @Override
    public String getInventoryName() {
        return this.hasCustomName() ? this.getCustomName() : Names.Containers.INTERFACE;
    }

    @Override
    public boolean hasCustomInventoryName() {
        return this.hasCustomName();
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
        return storageFacade.isItemValidForSlot(slot, stack);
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

    public FluidStack getFluid() {
        return storageFacade.getFluid();
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public int receiveGas(ForgeDirection from, GasStack stack) {
        return storageFacade.receiveGas(from, stack, true);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        return storageFacade.receiveGas(from, stack, doTransfer);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public GasStack drawGas(ForgeDirection from, int amount) {
        return storageFacade.drawGas(from, amount, true);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
        return storageFacade.drawGas(from, amount, doTransfer);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public boolean canReceiveGas(ForgeDirection from, Gas type) {
        return storageFacade.canReceiveGas(from, type);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public boolean canDrawGas(ForgeDirection from, Gas type) {
        return storageFacade.canDrawGas(from, type);
    }

    @Optional.Method(modid = "Mekanism")
    public GasStack getGasContents() {
        return storageFacade.getGasContents();
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public boolean canTubeConnect(ForgeDirection side) {
        return storageFacade.canTubeConnect();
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

    public int getHoppingMode(ForgeDirection from) {
        return storageFacade.getHoppingMode(from);
    }

    @Override
    public boolean acceptsEnergyFrom(net.minecraft.tileentity.TileEntity emitter, ForgeDirection direction) {
        return Reference.IC2_AVAILABLE && IC2EnergyHelper.canAccept(getStorageEU(), true);
    }

    @Override
    public double getDemandedEnergy() {
        EUStorageAccess storage = getStorageEU();
        return IC2EnergyHelper.canAccept(storage, true) ? storage.getEUCapacity() - storage.getEUStored() : 0.0D;
    }

    @Override
    public int getSinkTier() {
        return IC2EnergyHelper.tier();
    }

    @Override
    public double injectEnergy(ForgeDirection from, double amount, double voltage) {
        EUStorageAccess storage = getStorageEU();
        double accepted = IC2EnergyHelper.receive(storage, amount, true, false);
        return amount - accepted;
    }

    @Override
    public boolean emitsEnergyTo(net.minecraft.tileentity.TileEntity receiver, ForgeDirection direction) {
        return Reference.IC2_AVAILABLE && IC2EnergyHelper.canEmit(getStorageEU(), true);
    }

    @Override
    public double getOfferedEnergy() {
        EUStorageAccess storage = getStorageEU();
        return IC2EnergyHelper.canEmit(storage, true) ? storage.getEUStored() : 0.0D;
    }

    @Override
    public void drawEnergy(double amount) {
        IC2EnergyHelper.extract(getStorageEU(), amount, true, false);
    }

    @Override
    public int getSourceTier() {
        return IC2EnergyHelper.tier();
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
    public Node node() {
        return integrations.node();
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public void onConnect(Node node) {
        integrations.onConnect(node);
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public void onDisconnect(Node node) {
        integrations.onDisconnect(node);
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public void onMessage(Message message) {
        integrations.onMessage(message);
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
