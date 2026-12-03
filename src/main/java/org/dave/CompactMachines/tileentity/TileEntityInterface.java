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

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.SharedStorageHandler;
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
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Reference;

import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.util.AECableType;
import cofh.api.energy.IEnergyHandler;
import cpw.mods.fml.common.Optional;
import li.cil.oc.api.network.Environment;
import li.cil.oc.api.network.Message;
import li.cil.oc.api.network.Node;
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
    Environment, IManaPool, IEssentiaTransport, ISidedPneumaticMachine, IManoMeasurable {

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

    private boolean hasRoom() {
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

    public FluxSharedStorage getStorageFlux() {
        return (FluxSharedStorage) getStorageForSide("flux");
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

        deinitialize();
    }

    @Override
    public void invalidate() {
        super.invalidate();

        deinitialize();
    }

    public void deinitialize() {
        if (!hasRoom()) {
            return;
        }

        OpenComputersSharedStorage storageOC = getStorageOC();
        if (Reference.OC_AVAILABLE && !worldObj.isRemote && storageOC != null) {
            Node node = storageOC.getNode();
            if (node != null) {
                node.remove();
            }
        }

        PneumaticCraftSharedStorage storagePC = getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storagePC != null) {
            storagePC.invalidateInterfaceAirHandler();
        }
    }

    @Override
    public void validate() {
        super.validate();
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
        PneumaticCraftSharedStorage storage = getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storage != null && storage.isInterfaceValid()) {
            storage.getInterfaceAirHandler()
                .readFromNBTI(tag);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("side", side);
        tag.setInteger("coords", coords);
    }

    @Override
    protected void writeSyncNBT(NBTTagCompound tag) {
        PneumaticCraftSharedStorage storage = getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storage != null && storage.isInterfaceValid()) {
            storage.getInterfaceAirHandler()
                .writeToNBTI(tag);
        }
    }

    @Override
    public void updateEntity() {
        super.updateEntity();

        if (!hasRoom()) {
            return;
        }

        if (Reference.PR_AVAILABLE) {
            updateIncomingSignals();
        }

        if (Reference.PNEUMATICCRAFT_AVAILABLE) {
            PneumaticCraftSharedStorage storagePC = getStoragePneumaticCraft();
            if (storagePC != null) {
                if (!storagePC.isInterfaceValid()) {
                    storagePC.validateInterfaceAirHandler(this);
                    ForgeDirection opposite = ForgeDirection.getOrientation(side)
                        .getOpposite();
                    int x = xCoord + opposite.offsetX;
                    int y = yCoord + opposite.offsetY;
                    int z = zCoord + opposite.offsetZ;
                    worldObj.notifyBlockOfNeighborChange(x, y, z, worldObj.getBlock(xCoord, yCoord, zCoord));
                }

                if (storagePC.isInterfaceValid()) {
                    storagePC.getInterfaceAirHandler()
                        .updateEntityI();
                }
            }
        }

        if (worldObj.isRemote) {
            return;
        }

        if (Reference.OC_AVAILABLE) {
            OpenComputersSharedStorage storageOC = getStorageOC();
            Node node = storageOC == null ? null : storageOC.getNode();

            if (node != null && node.network() == null) {
                li.cil.oc.api.Network.joinOrCreateNetwork(this);
            }
        }

        if (Reference.AE_AVAILABLE) {
            getGridNode(ForgeDirection.UNKNOWN);
        }

        ForgeDirection dir = ForgeDirection.getOrientation(side)
            .getOpposite();
        TileEntity tileEntityInside = worldObj
            .getTileEntity(xCoord + dir.offsetX, yCoord + dir.offsetY, zCoord + dir.offsetZ);

        if (tileEntityInside != null) {
            SharedStorageHandler handler = storageHandler();
            if (handler != null) {
                for (AbstractSharedStorage storage : handler.getAllHoppingStorages(coords, side)) {
                    if (storage instanceof AbstractHoppingStorage) {
                        hopStorage((AbstractHoppingStorage) storage, tileEntityInside);
                    }
                }
            }
        }
    }

    private void updateIncomingSignals() {
        if (!hasRoom() || !ConfigurationHandler.enableIntegrationProjectRed || worldObj.isRemote) {
            return;
        }

        BRSharedStorage storage = getStorageBR();
        if (storage == null) {
            return;
        }

        boolean haveChanges = false;

        byte[] previous = storage.interfaceBundledSignal;
        byte[] current = ProjectRedAPI.transmissionAPI.getBundledInput(
            worldObj,
            xCoord,
            yCoord,
            zCoord,
            ForgeDirection.getOrientation(side)
                .getOpposite()
                .ordinal());
        if (current != null) {
            for (int i = 0; i < current.length; i++) {
                if (previous[i] != current[i]) {
                    haveChanges = true;
                    previous[i] = current[i];
                }
            }
        }

        if (haveChanges) {
            storage.machineNeedsNotify = true;
            storage.setDirty();
        }
    }

    private void hopStorage(AbstractHoppingStorage storage, TileEntity tileEntityInside) {
        if (storage != null && (storage.getHoppingMode() == 4 || (storage.getHoppingMode() == 1
            || storage.getHoppingMode() == 3 && storage.isAutoHoppingToInside() == true))) {
            storage.hopToTileEntity(tileEntityInside, false);
        }
    }

    @Override
    public int getSizeInventory() {
        ItemSharedStorage storage = getStorageItem();
        return storage == null ? 0 : storage.getSizeInventory();
    }

    @Override
    public ItemStack getStackInSlot(int var1) {
        ItemSharedStorage storage = getStorageItem();
        return storage == null ? null : storage.getStackInSlot(var1);
    }

    @Override
    public ItemStack decrStackSize(int var1, int var2) {
        ItemSharedStorage storage = getStorageItem();
        return storage == null ? null : storage.decrStackSize(var1, var2);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int var1) {
        ItemSharedStorage storage = getStorageItem();
        return storage == null ? null : storage.getStackInSlotOnClosing(var1);
    }

    @Override
    public void setInventorySlotContents(int var1, ItemStack var2) {
        ItemSharedStorage storage = getStorageItem();
        if (storage == null) {
            return;
        }

        storage.setAutoHoppingToInside(false);
        storage.setDirty();
        storage.setInventorySlotContents(var1, var2);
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
    public boolean isItemValidForSlot(int i, ItemStack itemstack) {
        return hasRoom();
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (!hasRoom() || resource == null) {
            return 0;
        }

        FluidSharedStorage storage = getStorageFluid();
        if (storage == null) {
            return 0;
        }

        if (doFill) {
            storage.setAutoHoppingToInside(false);
            storage.setDirty();
        }
        return storage.fill(from, resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        FluidSharedStorage storage = getStorageFluid();
        return storage == null ? null : storage.drain(from, maxDrain, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        FluidSharedStorage storage = getStorageFluid();
        return storage == null ? null : storage.drain(from, resource, doDrain);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        FluidSharedStorage storage = getStorageFluid();
        return storage != null && storage.canDrain(from, fluid);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        FluidSharedStorage storage = getStorageFluid();
        return storage != null && storage.canFill(from, fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        FluidSharedStorage storage = getStorageFluid();
        return storage == null ? new FluidTankInfo[0] : storage.getTankInfo(from);
    }

    public FluidStack getFluid() {
        FluidSharedStorage storage = getStorageFluid();
        return storage == null ? null : storage.getFluid();
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public int receiveGas(ForgeDirection from, GasStack stack) {
        return receiveGas(from, stack, true);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        if (!ConfigurationHandler.enableIntegrationMekanism || stack == null || stack.amount <= 0) {
            return 0;
        }

        GasSharedStorage storage = getStorageGas();
        if (storage == null) {
            return 0;
        }

        int received = storage.receiveGas(from, stack, doTransfer);
        if (doTransfer && received > 0) {
            storage.setAutoHoppingToInside(false);
            storage.setDirty();
        }
        return received;
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public GasStack drawGas(ForgeDirection from, int amount) {
        return drawGas(from, amount, true);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
        GasSharedStorage storage = getStorageGas();
        return storage == null ? null : storage.drawGas(from, amount, doTransfer);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public boolean canReceiveGas(ForgeDirection from, Gas type) {
        GasSharedStorage storage = getStorageGas();
        return storage != null && storage.canReceiveGas(from, type);
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public boolean canDrawGas(ForgeDirection from, Gas type) {
        GasSharedStorage storage = getStorageGas();
        return storage != null && storage.canDrawGas(from, type);
    }

    @Optional.Method(modid = "Mekanism")
    public GasStack getGasContents() {
        GasSharedStorage storage = getStorageGas();
        return storage == null ? null : storage.getGasContents();
    }

    @Override
    @Optional.Method(modid = "Mekanism")
    public boolean canTubeConnect(ForgeDirection side) {
        return hasRoom() && ConfigurationHandler.enableIntegrationMekanism;
    }

    @Override
    public boolean canConnectEnergy(ForgeDirection from) {
        return hasRoom();
    }

    @Override
    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        if (!hasRoom()) {
            return 0;
        }

        FluxSharedStorage storage = getStorageFlux();
        if (storage == null) {
            return 0;
        }

        if (!simulate && maxReceive > 0) {
            storage.setAutoHoppingToInside(false);
            storage.setDirty();
        }
        return storage.receiveEnergy(maxReceive, simulate);
    }

    @Override
    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        FluxSharedStorage storage = getStorageFlux();
        return storage == null ? 0 : storage.extractEnergy(maxExtract, simulate);
    }

    @Override
    public int getEnergyStored(ForgeDirection from) {
        FluxSharedStorage storage = getStorageFlux();
        return storage == null ? 0 : storage.getEnergyStored();
    }

    @Override
    public int getMaxEnergyStored(ForgeDirection from) {
        FluxSharedStorage storage = getStorageFlux();
        return storage == null ? 0 : storage.getMaxEnergyStored();
    }

    public int getHoppingMode(ForgeDirection from) {
        FluxSharedStorage storage = getStorageFlux();
        return storage == null ? 0 : storage.getHoppingMode();
    }

    public CMGridBlock getGridBlock(ForgeDirection dir) {
        if (gridBlock == null) {
            gridBlock = new CMGridBlock(this);
        }

        return gridBlock;
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public IGridNode getGridNode(ForgeDirection dir) {
        if (worldObj.isRemote) {
            return null;
        }

        if (!ConfigurationHandler.enableIntegrationAE2) {
            return null;
        }

        AESharedStorage storage = getStorageAE();
        return storage == null ? null : storage.getInterfaceNode(getGridBlock(dir));
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public AECableType getCableConnectionType(ForgeDirection dir) {
        return AECableType.DENSE;
    }

    @Optional.Method(modid = "appliedenergistics2")
    @Override
    public void securityBreak() {}

    @Override
    @Optional.Method(modid = "ProjRed|Transmission")
    public byte[] getBundledSignal(int dir) {
        if (!ConfigurationHandler.enableIntegrationProjectRed || !hasRoom()) {
            return null;
        }

        BRSharedStorage storage = getStorageBR();
        if (storage == null) {
            return null;
        }

        byte[] current = storage.machineBundledSignal;

        if (current == null) {
            return null;
        }

        byte[] result = new byte[current.length];
        for (int i = 0; i < current.length; i++) {
            // Output = Opposite-Input unless Opposite-Output is made by us
            int a = current[i] & 255;
            int b = storage.machineOutputtedSignal[i] & 255;
            int c = a;
            if (b > 0) {
                continue;
            }

            result[i] = (byte) c;
        }

        if (!java.util.Arrays.equals(storage.interfaceOutputtedSignal, result)) {
            storage.interfaceOutputtedSignal = result;
            storage.setDirty();
        }

        // LogHelper.info("Interface outputting to " + ForgeDirection.getOrientation(dir) + ": " +
        // getByteString(result));

        return result;
    }

    @Override
    @Optional.Method(modid = "ProjRed|Transmission")
    public boolean canConnectBundled(int side) {
        return hasRoom() && side >= 0 && side < 6 && ConfigurationHandler.enableIntegrationProjectRed;
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public Node node() {
        if (!ConfigurationHandler.enableIntegrationOpenComputers || !hasRoom()) {
            return null;
        }

        OpenComputersSharedStorage storage = getStorageOC();
        return storage == null ? null : storage.getNode();
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public void onConnect(Node node) {}

    @Override
    @Optional.Method(modid = "OpenComputers")
    public void onDisconnect(Node node) {}

    @Override
    @Optional.Method(modid = "OpenComputers")
    public void onMessage(Message message) {}

    @Override
    @Optional.Method(modid = "Botania")
    public boolean isFull() {
        BotaniaSharedStorage storage = getStorageBotania();
        return storage == null || storage.isFull();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public void recieveMana(int mana) {
        BotaniaSharedStorage storage = getStorageBotania();
        if (storage != null) {
            storage.recieveMana(mana);
        }
    }

    @Override
    @Optional.Method(modid = "Botania")
    public boolean canRecieveManaFromBursts() {
        BotaniaSharedStorage storage = getStorageBotania();
        return storage != null && storage.canRecieveManaFromBursts();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public int getCurrentMana() {
        BotaniaSharedStorage storage = getStorageBotania();
        return storage == null ? 0 : storage.getCurrentMana();
    }

    @Override
    @Optional.Method(modid = "Botania")
    public boolean isOutputtingPower() {
        BotaniaSharedStorage storage = getStorageBotania();
        return storage != null && storage.isOutputtingPower();
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean isConnectable(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return false;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage != null && storage.isConnectable(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canInputFrom(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return false;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage != null && storage.canInputFrom(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean canOutputTo(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return false;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage != null && storage.canOutputTo(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(Aspect aspect, int amount) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public Aspect getSuctionType(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return null;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage == null ? null : storage.getSuctionType(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getSuctionAmount(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return 0;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage == null ? 0 : storage.getSuctionAmount(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return 0;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage == null ? 0 : storage.takeEssentia(aspect, amount, face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return 0;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage == null ? 0 : storage.addEssentia(aspect, amount, face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public Aspect getEssentiaType(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return null;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage == null ? null : storage.getEssentiaType(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getEssentiaAmount(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return 0;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage == null ? 0 : storage.getEssentiaAmount(face);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int getMinimumSuction() {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return Integer.MAX_VALUE;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage == null ? Integer.MAX_VALUE : storage.getMinimumSuction();
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean renderExtendedTube() {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !hasRoom()) {
            return false;
        }
        ThaumcraftSharedStorage storage = getStorageThaumcraft();
        return storage != null && storage.renderExtendedTube();
    }

    @Override
    @Optional.Method(modid = "PneumaticCraft")
    public IAirHandler getAirHandler(ForgeDirection side) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft || !hasRoom()) {
            return null;
        }

        PneumaticCraftSharedStorage storage = getStoragePneumaticCraft();
        return storage != null && storage.isInterfaceValid() ? storage.getInterfaceAirHandler() : null;
    }

    @Override
    @Optional.Method(modid = "PneumaticCraft")
    public void printManometerMessage(EntityPlayer player, List<String> curInfo) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft) {
            return;
        }
        PneumaticCraftSharedStorage storage = getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storage != null && storage.isInterfaceValid()) {
            storage.getInterfaceAirHandler()
                .printManometerMessage(player, curInfo);
        }
    }

    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft || !hasRoom()) {
            return;
        }

        PneumaticCraftSharedStorage storage = getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storage != null && storage.isInterfaceValid()) {
            storage.getInterfaceAirHandler()
                .onNeighborChange();
        }
    }
}
