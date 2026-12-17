package org.dave.CompactMachines.tileentity;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.integration.appeng.AESharedStorage;
import org.dave.CompactMachines.integration.appeng.CMGridBlock;
import org.dave.CompactMachines.integration.computercraft.ComputerCraftIntegration;
import org.dave.CompactMachines.integration.ic2.IC2EnergyHelper;
import org.dave.CompactMachines.machines.tools.RedstoneTunnelTools;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Reference;

import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.util.AECableType;
import cofh.api.energy.IEnergyHandler;
import cpw.mods.fml.common.Optional;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;
import mekanism.api.gas.ITubeConnection;
import mrtjp.projectred.api.IBundledEmitter;
import mrtjp.projectred.api.IBundledTile;
import pneumaticCraft.api.tileentity.IAirHandler;
import pneumaticCraft.api.tileentity.IManoMeasurable;
import pneumaticCraft.api.tileentity.ISidedPneumaticMachine;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import vazkii.botania.api.mana.IManaBlock;
import vazkii.botania.api.mana.IManaPool;
import vazkii.botania.api.mana.IManaReceiver;

/**
 * A wall port. Every supported resource is proxied directly to the matching face of the entangled machine or to an
 * optional transport endpoint; wall tunnels no longer contain shared buffers.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "appeng.api.networking.IGridHost", modid = "appliedenergistics2"),
    @Optional.Interface(iface = "mekanism.api.gas.IGasHandler", modid = "Mekanism"),
    @Optional.Interface(iface = "mekanism.api.gas.ITubeConnection", modid = "Mekanism"),
    @Optional.Interface(iface = "vazkii.botania.api.mana.IManaPool", modid = "Botania"),
    @Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = "ProjRed|Transmission"),
    @Optional.Interface(iface = "pneumaticCraft.api.tileentity.ISidedPneumaticMachine", modid = "PneumaticCraft"),
    @Optional.Interface(iface = "pneumaticCraft.api.tileentity.IManoMeasurable", modid = "PneumaticCraft"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IEssentiaTransport", modid = "Thaumcraft") })
public class TileEntityTunnel extends TileEntityCM
    implements ISidedInventory, IFluidHandler, IEnergyHandler, IEnergySink, IEnergySource, IGridHost, IGasHandler,
    ITubeConnection, IManaPool, IBundledTile, ISidedPneumaticMachine, IManoMeasurable, IEssentiaTransport {

    public int coords = -1;
    public int side = -1;

    private String originalBlockName;
    private int originalBlockMeta;
    private boolean ic2Loaded;
    private CMGridBlock gridBlock;
    private IGridNode gridNode;
    private boolean redstoneOutput;
    private int lastOutputSignal = -1;
    private int lastInputSignal = -1;

    // Transient wired-network bridge state. ComputerCraft bridges are not persisted; they are recreated only while
    // both endpoint tiles are loaded and this tile reconciles on the server thread.
    private Object computerCraftBridge;
    private TileEntity computerCraftInsideEndpoint;
    private TileEntity computerCraftOutsideEndpoint;
    private boolean computerCraftBridgeDirty = true;
    private int computerCraftRetryCooldown;

    public boolean hasRoom() {
        return coords >= 0 && side >= 0 && side < 6 && worldObj != null;
    }

    public void setSide(int side) {
        this.side = side;
        markComputerCraftBridgeDirty();
        markDirty();
    }

    public void setCoords(int coords) {
        this.coords = coords;
        markComputerCraftBridgeDirty();
        markDirty();
    }

    public void setCoordSide(int coords, int side) {
        this.coords = coords;
        this.side = side;
        markComputerCraftBridgeDirty();
        markDirty();
    }

    public Object getComputerCraftBridge() {
        return computerCraftBridge;
    }

    public TileEntity getComputerCraftInsideEndpoint() {
        return computerCraftInsideEndpoint;
    }

    public TileEntity getComputerCraftOutsideEndpoint() {
        return computerCraftOutsideEndpoint;
    }

    public void setComputerCraftBridgeState(Object bridge, TileEntity inside, TileEntity outside) {
        this.computerCraftBridge = bridge;
        this.computerCraftInsideEndpoint = inside;
        this.computerCraftOutsideEndpoint = outside;
    }

    public void clearComputerCraftBridgeState() {
        this.computerCraftBridge = null;
        this.computerCraftInsideEndpoint = null;
        this.computerCraftOutsideEndpoint = null;
    }

    public boolean isComputerCraftBridgeDirty() {
        return computerCraftBridgeDirty;
    }

    public void setComputerCraftBridgeDirty(boolean dirty) {
        this.computerCraftBridgeDirty = dirty;
    }

    public void markComputerCraftBridgeDirty() {
        this.computerCraftBridgeDirty = true;
    }

    public int getComputerCraftRetryCooldown() {
        return computerCraftRetryCooldown;
    }

    public void setComputerCraftRetryCooldown(int ticks) {
        this.computerCraftRetryCooldown = ticks;
    }

    public void detachComputerCraftBridge() {
        if (Reference.CC_AVAILABLE) {
            ComputerCraftIntegration.detach(this);
        } else {
            markComputerCraftBridgeDirty();
        }
    }

    public void setOriginalBlock(Block block, int meta) {
        originalBlockName = block == null ? null : Block.blockRegistry.getNameForObject(block);
        originalBlockMeta = meta;
    }

    public Block getOriginalBlock() {
        return originalBlockName == null ? null : Block.getBlockFromName(originalBlockName);
    }

    public int getOriginalBlockMeta() {
        return originalBlockMeta;
    }

    private IInventory getOutsideInventory() {
        return TunnelLinkResolver.getOutsideInventory(this);
    }

    private IFluidHandler getOutsideFluidHandler() {
        return TunnelLinkResolver.getOutsideFluidHandler(this);
    }

    private IEnergyHandler getOutsideEnergyHandler() {
        return TunnelLinkResolver.getOutsideEnergyHandler(this);
    }

    private ForgeDirection outsideAccessSide() {
        return ForgeDirection.getOrientation(side)
            .getOpposite();
    }

    @Override
    public void validate() {
        super.validate();
        if (Reference.IC2_AVAILABLE && !worldObj.isRemote && !ic2Loaded) {
            IC2EnergyHelper.load(this);
            ic2Loaded = true;
        }
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (!worldObj.isRemote && Reference.AE_AVAILABLE && ConfigurationHandler.enableIntegrationAE2) {
            getGridNode(ForgeDirection.UNKNOWN);
        }

        if (worldObj != null && !worldObj.isRemote && Reference.CC_AVAILABLE) {
            if (ConfigurationHandler.enableIntegrationComputerCraft && coords >= 0 && side >= 0 && side <= 5) {
                ComputerCraftIntegration.reconcile(this);
            } else {
                ComputerCraftIntegration.detach(this);
            }
        }

        if (worldObj == null || worldObj.isRemote || coords < 0 || side < 0 || side > 5) {
            return;
        }

        if (redstoneOutput) {
            if (updateOutputSignal(getInsideSignal(xCoord, yCoord, zCoord))) {
                RedstoneTunnelTools.notifyMachineNeighbors(coords);
            }
            return;
        }

        int signal = getSignal();
        if (signal != lastInputSignal) {
            lastInputSignal = signal;
            markDirty();
            worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, ModBlocks.tunnel);
        }
    }

    public boolean isRedstoneOutput() {
        return redstoneOutput;
    }

    public void setRedstoneOutput(boolean output) {
        this.redstoneOutput = output;
        lastOutputSignal = -1;
        lastInputSignal = -1;
        markDirty();
    }

    public void toggleRedstoneOutput() {
        setRedstoneOutput(!redstoneOutput);
    }

    public int getSignal() {
        return redstoneOutput ? 0 : RedstoneTunnelTools.getOutsideSignal(coords, side);
    }

    public boolean updateOutputSignal(int signal) {
        if (lastOutputSignal == signal) {
            return false;
        }
        lastOutputSignal = signal;
        markDirty();
        return true;
    }

    public int getInsideSignal(int x, int y, int z) {
        return RedstoneTunnelTools.getInsideSignal(coords, side, new net.minecraft.util.ChunkCoordinates(x, y, z));
    }

    private AESharedStorage getStorageAE() {
        if (!hasRoom() || worldObj == null) {
            return null;
        }
        SharedStorageHandler handler = SharedStorageHandler.instance(worldObj.isRemote);
        return handler == null ? null : (AESharedStorage) handler.getStorage(coords, side, "appeng");
    }

    private CMGridBlock getGridBlock() {
        if (gridBlock == null) {
            gridBlock = new CMGridBlock(this);
        }
        return gridBlock;
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public IGridNode getGridNode(ForgeDirection dir) {
        if (worldObj == null || worldObj.isRemote || !ConfigurationHandler.enableIntegrationAE2) {
            return null;
        }
        AESharedStorage storage = getStorageAE();
        if (storage != null) {
            // getInterfaceNode retries pending machine-node links, which may have been created after this tunnel.
            gridNode = storage.getInterfaceNode(getGridBlock());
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

    private void destroyAE() {
        if (!Reference.AE_AVAILABLE) {
            return;
        }
        if (gridNode != null) {
            AESharedStorage storage = getStorageAE();
            if (storage != null) {
                storage.destroyInterfaceNode();
            }
            gridNode = null;
        }
        gridBlock = null;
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
        detachComputerCraftBridge();
        unloadIC2();
        destroyAE();
    }

    @Override
    public void invalidate() {
        super.invalidate();
        detachComputerCraftBridge();
        unloadIC2();
        destroyAE();
    }

    @Override
    public boolean canConnectEnergy(ForgeDirection from) {
        return hasRoom();
    }

    @Override
    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        IEnergyHandler handler = getOutsideEnergyHandler();
        return handler == null ? 0 : handler.receiveEnergy(outsideAccessSide(), maxReceive, simulate);
    }

    @Override
    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        IEnergyHandler handler = getOutsideEnergyHandler();
        return handler == null ? 0 : handler.extractEnergy(outsideAccessSide(), maxExtract, simulate);
    }

    @Override
    public int getEnergyStored(ForgeDirection from) {
        IEnergyHandler handler = getOutsideEnergyHandler();
        return handler == null ? 0 : handler.getEnergyStored(outsideAccessSide());
    }

    @Override
    public int getMaxEnergyStored(ForgeDirection from) {
        IEnergyHandler handler = getOutsideEnergyHandler();
        return handler == null ? 0 : handler.getMaxEnergyStored(outsideAccessSide());
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public int receiveGas(ForgeDirection from, GasStack stack) {
        return receiveGas(from, stack, true);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        IGasHandler handler = TunnelLinkResolver.getOutsideGasHandler(this);
        return handler == null ? 0 : handler.receiveGas(outsideAccessSide(), stack, doTransfer);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public GasStack drawGas(ForgeDirection from, int amount) {
        return drawGas(from, amount, true);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
        IGasHandler handler = TunnelLinkResolver.getOutsideGasHandler(this);
        return handler == null ? null : handler.drawGas(outsideAccessSide(), amount, doTransfer);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public boolean canReceiveGas(ForgeDirection from, Gas gas) {
        IGasHandler handler = TunnelLinkResolver.getOutsideGasHandler(this);
        return handler != null && handler.canReceiveGas(outsideAccessSide(), gas);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public boolean canDrawGas(ForgeDirection from, Gas gas) {
        IGasHandler handler = TunnelLinkResolver.getOutsideGasHandler(this);
        return handler != null && handler.canDrawGas(outsideAccessSide(), gas);
    }

    @Optional.Method(modid = "Mekanism")
    @Override
    public boolean canTubeConnect(ForgeDirection side) {
        return hasRoom() && ConfigurationHandler.enableIntegrationMekanism;
    }

    @Optional.Method(modid = "Botania")
    @Override
    public boolean isFull() {
        IManaBlock block = TunnelLinkResolver.getOutsideManaBlock(this);
        return !(block instanceof IManaReceiver) || ((IManaReceiver) block).isFull();
    }

    @Optional.Method(modid = "Botania")
    @Override
    public void recieveMana(int mana) {
        IManaBlock block = TunnelLinkResolver.getOutsideManaBlock(this);
        if (block instanceof IManaReceiver) {
            ((IManaReceiver) block).recieveMana(mana);
        }
    }

    @Optional.Method(modid = "Botania")
    @Override
    public boolean canRecieveManaFromBursts() {
        IManaBlock block = TunnelLinkResolver.getOutsideManaBlock(this);
        return block instanceof IManaReceiver && ((IManaReceiver) block).canRecieveManaFromBursts();
    }

    @Optional.Method(modid = "Botania")
    @Override
    public int getCurrentMana() {
        IManaBlock block = TunnelLinkResolver.getOutsideManaBlock(this);
        return block == null ? 0 : block.getCurrentMana();
    }

    @Optional.Method(modid = "Botania")
    @Override
    public boolean isOutputtingPower() {
        IManaBlock block = TunnelLinkResolver.getOutsideManaBlock(this);
        return block instanceof IManaPool && ((IManaPool) block).isOutputtingPower();
    }

    @Optional.Method(modid = "ProjRed|Transmission")
    @Override
    public byte[] getBundledSignal(int dir) {
        if (!ConfigurationHandler.enableIntegrationProjectRed) {
            return null;
        }
        IBundledEmitter emitter = TunnelLinkResolver.getOutsideBundledEmitter(this);
        return emitter == null ? null : emitter.getBundledSignal(outsideAccessSide().ordinal());
    }

    @Optional.Method(modid = "ProjRed|Transmission")
    @Override
    public boolean canConnectBundled(int side) {
        return hasRoom() && ConfigurationHandler.enableIntegrationProjectRed;
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public boolean isConnectable(ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return false;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport != null && transport.isConnectable(outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public boolean canInputFrom(ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return false;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport != null && transport.canInputFrom(outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public boolean canOutputTo(ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return false;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport != null && transport.canOutputTo(outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public void setSuction(Aspect aspect, int amount) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        if (transport != null) {
            transport.setSuction(aspect, amount);
        }
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public Aspect getSuctionType(ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return null;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport == null ? null : transport.getSuctionType(outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public int getSuctionAmount(ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return 0;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport == null ? 0 : transport.getSuctionAmount(outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return 0;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport == null ? 0 : transport.takeEssentia(aspect, amount, outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return 0;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport == null ? 0 : transport.addEssentia(aspect, amount, outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public Aspect getEssentiaType(ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return null;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport == null ? null : transport.getEssentiaType(outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public int getEssentiaAmount(ForgeDirection face) {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return 0;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport == null ? 0 : transport.getEssentiaAmount(outsideAccessSide());
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public int getMinimumSuction() {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return Integer.MAX_VALUE;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport == null ? Integer.MAX_VALUE : transport.getMinimumSuction();
    }

    @Optional.Method(modid = "Thaumcraft")
    @Override
    public boolean renderExtendedTube() {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationThaumcraft) {
            return false;
        }
        IEssentiaTransport transport = TunnelLinkResolver.getOutsideEssentiaTransport(this);
        return transport != null && transport.renderExtendedTube();
    }

    @Optional.Method(modid = "PneumaticCraft")
    @Override
    public IAirHandler getAirHandler(ForgeDirection side) {
        return ConfigurationHandler.enableIntegrationPneumaticCraft ? TunnelLinkResolver.getOutsideAirHandler(this)
            : null;
    }

    @Optional.Method(modid = "PneumaticCraft")
    @Override
    public void printManometerMessage(net.minecraft.entity.player.EntityPlayer player, java.util.List<String> lines) {
        IAirHandler handler = getAirHandler(ForgeDirection.UNKNOWN);
        if (handler != null) {
            handler.printManometerMessage(player, lines);
        }
    }

    @Override
    public boolean acceptsEnergyFrom(TileEntity emitter, ForgeDirection direction) {
        IEnergySink sink = TunnelLinkResolver.getOutsideEnergySink(this);
        return sink != null ? sink.acceptsEnergyFrom(emitter, outsideAccessSide()) : hasRoom();
    }

    @Override
    public double getDemandedEnergy() {
        IEnergySink sink = TunnelLinkResolver.getOutsideEnergySink(this);
        if (sink != null) {
            return sink.getDemandedEnergy();
        }
        return Math.max(0.0D, EUCableHandoff.capacity() - EUCableHandoff.getToOutside(coords, side));
    }

    @Override
    public int getSinkTier() {
        IEnergySink sink = TunnelLinkResolver.getOutsideEnergySink(this);
        return sink == null ? IC2EnergyHelper.MAX_CABLE_TIER : sink.getSinkTier();
    }

    @Override
    public double injectEnergy(ForgeDirection from, double amount, double voltage) {
        IEnergySink sink = TunnelLinkResolver.getOutsideEnergySink(this);
        if (sink != null) {
            return sink.injectEnergy(outsideAccessSide(), amount, voltage);
        }
        return amount - EUCableHandoff.receiveToOutside(coords, side, amount);
    }

    @Override
    public boolean emitsEnergyTo(TileEntity receiver, ForgeDirection direction) {
        IEnergySource source = TunnelLinkResolver.getOutsideEnergySource(this);
        return source != null ? source.emitsEnergyTo(receiver, outsideAccessSide()) : hasRoom();
    }

    @Override
    public double getOfferedEnergy() {
        IEnergySource source = TunnelLinkResolver.getOutsideEnergySource(this);
        if (source != null) {
            return source.getOfferedEnergy();
        }
        return EUCableHandoff.getToInside(coords, side);
    }

    @Override
    public void drawEnergy(double amount) {
        IEnergySource source = TunnelLinkResolver.getOutsideEnergySource(this);
        if (source != null) {
            source.drawEnergy(Math.min(amount, source.getOfferedEnergy()));
            return;
        }
        EUCableHandoff.extractToInside(coords, side, amount);
    }

    @Override
    public int getSourceTier() {
        IEnergySource source = TunnelLinkResolver.getOutsideEnergySource(this);
        return source == null ? IC2EnergyHelper.MAX_CABLE_TIER : source.getSourceTier();
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler == null ? 0 : handler.fill(outsideAccessSide(), resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler == null ? null : handler.drain(outsideAccessSide(), maxDrain, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler == null ? null : handler.drain(outsideAccessSide(), resource, doDrain);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler != null && handler.canDrain(outsideAccessSide(), fluid);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler != null && handler.canFill(outsideAccessSide(), fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        IFluidHandler handler = getOutsideFluidHandler();
        return handler == null ? new FluidTankInfo[0] : handler.getTankInfo(outsideAccessSide());
    }

    public FluidStack getFluid() {
        IFluidHandler handler = getOutsideFluidHandler();
        if (handler == null) {
            return null;
        }
        FluidTankInfo[] info = handler.getTankInfo(outsideAccessSide());
        return info == null || info.length == 0 ? null : info[0].fluid;
    }

    private int[] accessibleSlots(IInventory inventory) {
        if (inventory instanceof ISidedInventory) {
            int[] slots = ((ISidedInventory) inventory).getAccessibleSlotsFromSide(outsideAccessSide().ordinal());
            return slots == null ? new int[0] : slots;
        }

        int[] slots = new int[inventory.getSizeInventory()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public int getSizeInventory() {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? 1 : inventory.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? null : inventory.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? null : inventory.decrStackSize(slot, amount);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? null : inventory.getStackInSlotOnClosing(slot);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        IInventory inventory = getOutsideInventory();
        if (inventory == null) {
            return;
        }

        inventory.setInventorySlotContents(slot, stack);
        inventory.markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? 64 : inventory.getInventoryStackLimit();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return false;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        IInventory inventory = getOutsideInventory();
        return inventory != null && inventory.isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        IInventory inventory = getOutsideInventory();
        if (inventory == null) {
            return false;
        }
        if (inventory instanceof ISidedInventory) {
            return ((ISidedInventory) inventory).canInsertItem(slot, stack, outsideAccessSide().ordinal());
        }
        return inventory.isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        IInventory inventory = getOutsideInventory();
        if (inventory == null) {
            return false;
        }
        if (inventory instanceof ISidedInventory) {
            return ((ISidedInventory) inventory).canExtractItem(slot, stack, outsideAccessSide().ordinal());
        }
        return true;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        IInventory inventory = getOutsideInventory();
        return inventory == null ? new int[] { 0 } : accessibleSlots(inventory);
    }

    @Override
    public String getInventoryName() {
        return hasCustomName() ? getCustomName() : Names.Containers.TUNNEL;
    }

    @Override
    public boolean hasCustomInventoryName() {
        return hasCustomName();
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        coords = tag.hasKey("coords") ? tag.getInteger("coords") : -1;
        side = tag.hasKey("side") ? tag.getInteger("side") : -1;
        originalBlockName = tag.hasKey("originalBlock") ? tag.getString("originalBlock") : null;
        originalBlockMeta = tag.getInteger("originalBlockMeta");
        redstoneOutput = tag.hasKey("redstoneOutput") ? tag.getBoolean("redstoneOutput") : tag.getBoolean("output");
        lastOutputSignal = tag.hasKey("lastOutputSignal") ? tag.getInteger("lastOutputSignal") : -1;
        lastInputSignal = tag.hasKey("lastInputSignal") ? tag.getInteger("lastInputSignal") : -1;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("coords", coords);
        tag.setInteger("side", side);
        if (originalBlockName != null) {
            tag.setString("originalBlock", originalBlockName);
            tag.setInteger("originalBlockMeta", originalBlockMeta);
        }
        tag.setBoolean("redstoneOutput", redstoneOutput);
        tag.setInteger("lastOutputSignal", lastOutputSignal);
        tag.setInteger("lastInputSignal", lastInputSignal);
    }
}
