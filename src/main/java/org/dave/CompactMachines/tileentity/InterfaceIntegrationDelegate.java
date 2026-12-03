package org.dave.CompactMachines.tileentity;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.integration.appeng.AESharedStorage;
import org.dave.CompactMachines.integration.appeng.CMGridBlock;
import org.dave.CompactMachines.integration.botania.BotaniaSharedStorage;
import org.dave.CompactMachines.integration.bundledredstone.BRSharedStorage;
import org.dave.CompactMachines.integration.opencomputers.OpenComputersSharedStorage;
import org.dave.CompactMachines.integration.pneumaticcraft.PneumaticCraftSharedStorage;
import org.dave.CompactMachines.integration.thaumcraft.ThaumcraftSharedStorage;
import org.dave.CompactMachines.reference.Reference;

import appeng.api.networking.IGridNode;
import appeng.api.util.AECableType;
import cpw.mods.fml.common.Optional;
import li.cil.oc.api.network.Message;
import li.cil.oc.api.network.Node;
import mrtjp.projectred.api.ProjectRedAPI;
import pneumaticCraft.api.tileentity.IAirHandler;
import thaumcraft.api.aspects.Aspect;

/**
 * Optional-mod integration half of {@link TileEntityInterface}.
 */
public final class InterfaceIntegrationDelegate {

    private final TileEntityInterface machine;

    public InterfaceIntegrationDelegate(TileEntityInterface machine) {
        this.machine = machine;
    }

    public void deinitialize() {
        if (!machine.hasRoom()) {
            return;
        }

        OpenComputersSharedStorage storageOC = machine.getStorageOC();
        if (Reference.OC_AVAILABLE && machine.getWorldObj() != null
            && !machine.getWorldObj().isRemote
            && storageOC != null) {
            Node node = storageOC.getNode();
            if (node != null) {
                node.remove();
            }
        }

        if (Reference.AE_AVAILABLE) {
            AESharedStorage storageAE = machine.getStorageAE();
            if (storageAE != null) {
                storageAE.destroyInterfaceNode();
            }
        }

        PneumaticCraftSharedStorage storagePC = machine.getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storagePC != null) {
            storagePC.invalidateInterfaceAirHandler();
        }
    }

    public void update() {
        if (!machine.hasRoom()) {
            return;
        }

        if (Reference.PR_AVAILABLE) {
            updateIncomingSignals();
        }

        if (Reference.PNEUMATICCRAFT_AVAILABLE) {
            PneumaticCraftSharedStorage storagePC = machine.getStoragePneumaticCraft();
            if (storagePC != null) {
                if (!storagePC.isInterfaceValid()) {
                    storagePC.validateInterfaceAirHandler(machine);
                    ForgeDirection opposite = ForgeDirection.getOrientation(machine.side)
                        .getOpposite();
                    machine.getWorldObj()
                        .notifyBlockOfNeighborChange(
                            machine.xCoord + opposite.offsetX,
                            machine.yCoord + opposite.offsetY,
                            machine.zCoord + opposite.offsetZ,
                            machine.getWorldObj()
                                .getBlock(machine.xCoord, machine.yCoord, machine.zCoord));
                }

                if (storagePC.isInterfaceValid()) {
                    storagePC.getInterfaceAirHandler()
                        .updateEntityI();
                }
            }
        }
    }

    public void updateServer() {
        if (machine.getWorldObj() == null || machine.getWorldObj().isRemote) {
            return;
        }

        if (Reference.OC_AVAILABLE) {
            OpenComputersSharedStorage storageOC = machine.getStorageOC();
            Node node = storageOC == null ? null : storageOC.getNode();
            if (node != null && node.network() == null) {
                li.cil.oc.api.Network.joinOrCreateNetwork(machine);
            }
        }

        if (Reference.AE_AVAILABLE) {
            getGridNode(ForgeDirection.UNKNOWN);
        }
    }

    public void readSyncNBT(NBTTagCompound tag) {
        PneumaticCraftSharedStorage storage = machine.getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storage != null && storage.isInterfaceValid()) {
            storage.getInterfaceAirHandler()
                .readFromNBTI(tag);
        }
    }

    public void writeSyncNBT(NBTTagCompound tag) {
        PneumaticCraftSharedStorage storage = machine.getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storage != null && storage.isInterfaceValid()) {
            storage.getInterfaceAirHandler()
                .writeToNBTI(tag);
        }
    }

    private void updateIncomingSignals() {
        if (!machine.hasRoom() || !ConfigurationHandler.enableIntegrationProjectRed || machine.getWorldObj().isRemote) {
            return;
        }

        BRSharedStorage storage = machine.getStorageBR();
        if (storage == null) {
            return;
        }

        boolean haveChanges = false;
        byte[] previous = storage.interfaceBundledSignal;
        byte[] current = ProjectRedAPI.transmissionAPI.getBundledInput(
            machine.getWorldObj(),
            machine.xCoord,
            machine.yCoord,
            machine.zCoord,
            ForgeDirection.getOrientation(machine.side)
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

    public CMGridBlock getGridBlock(ForgeDirection dir) {
        if (machine.gridBlock == null) {
            machine.gridBlock = new CMGridBlock(machine);
        }
        return machine.gridBlock;
    }

    @Optional.Method(modid = "appliedenergistics2")
    public IGridNode getGridNode(ForgeDirection dir) {
        if (machine.getWorldObj() == null || machine.getWorldObj().isRemote) {
            return null;
        }
        if (!ConfigurationHandler.enableIntegrationAE2) {
            return null;
        }

        AESharedStorage storage = machine.getStorageAE();
        return storage == null ? null : storage.getInterfaceNode(getGridBlock(dir));
    }

    @Optional.Method(modid = "appliedenergistics2")
    public AECableType getCableConnectionType(ForgeDirection dir) {
        return AECableType.DENSE;
    }

    @Optional.Method(modid = "appliedenergistics2")
    public void securityBreak() {}

    @Optional.Method(modid = "ProjRed|Transmission")
    public byte[] getBundledSignal(int dir) {
        if (!ConfigurationHandler.enableIntegrationProjectRed || !machine.hasRoom()) {
            return null;
        }

        BRSharedStorage storage = machine.getStorageBR();
        if (storage == null) {
            return null;
        }
        byte[] current = storage.machineBundledSignal;
        if (current == null) {
            return null;
        }

        byte[] result = new byte[current.length];
        for (int i = 0; i < current.length; i++) {
            int a = current[i] & 255;
            int b = storage.machineOutputtedSignal[i] & 255;
            if (b > 0) {
                continue;
            }
            result[i] = (byte) a;
        }

        if (!java.util.Arrays.equals(storage.interfaceOutputtedSignal, result)) {
            storage.interfaceOutputtedSignal = result;
            storage.setDirty();
        }
        return result;
    }

    @Optional.Method(modid = "ProjRed|Transmission")
    public boolean canConnectBundled(int side) {
        return machine.hasRoom() && side >= 0 && side < 6 && ConfigurationHandler.enableIntegrationProjectRed;
    }

    @Optional.Method(modid = "OpenComputers")
    public Node node() {
        if (!ConfigurationHandler.enableIntegrationOpenComputers || !machine.hasRoom()) {
            return null;
        }
        OpenComputersSharedStorage storage = machine.getStorageOC();
        return storage == null ? null : storage.getNode();
    }

    @Optional.Method(modid = "OpenComputers")
    public void onConnect(Node node) {}

    @Optional.Method(modid = "OpenComputers")
    public void onDisconnect(Node node) {}

    @Optional.Method(modid = "OpenComputers")
    public void onMessage(Message message) {}

    @Optional.Method(modid = "Botania")
    public boolean isFull() {
        BotaniaSharedStorage storage = machine.getStorageBotania();
        return storage == null || storage.isFull();
    }

    @Optional.Method(modid = "Botania")
    public void recieveMana(int mana) {
        BotaniaSharedStorage storage = machine.getStorageBotania();
        if (storage != null) {
            storage.recieveMana(mana);
        }
    }

    @Optional.Method(modid = "Botania")
    public boolean canRecieveManaFromBursts() {
        BotaniaSharedStorage storage = machine.getStorageBotania();
        return storage != null && storage.canRecieveManaFromBursts();
    }

    @Optional.Method(modid = "Botania")
    public int getCurrentMana() {
        BotaniaSharedStorage storage = machine.getStorageBotania();
        return storage == null ? 0 : storage.getCurrentMana();
    }

    @Optional.Method(modid = "Botania")
    public boolean isOutputtingPower() {
        BotaniaSharedStorage storage = machine.getStorageBotania();
        return storage != null && storage.isOutputtingPower();
    }

    @Optional.Method(modid = "Thaumcraft")
    public boolean isConnectable(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return false;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage != null && storage.isConnectable(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public boolean canInputFrom(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return false;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage != null && storage.canInputFrom(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public boolean canOutputTo(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return false;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage != null && storage.canOutputTo(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(Aspect aspect, int amount) {}

    @Optional.Method(modid = "Thaumcraft")
    public Aspect getSuctionType(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return null;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage == null ? null : storage.getSuctionType(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int getSuctionAmount(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return 0;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage == null ? 0 : storage.getSuctionAmount(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return 0;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage == null ? 0 : storage.takeEssentia(aspect, amount, face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return 0;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage == null ? 0 : storage.addEssentia(aspect, amount, face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public Aspect getEssentiaType(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return null;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage == null ? null : storage.getEssentiaType(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int getEssentiaAmount(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return 0;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage == null ? 0 : storage.getEssentiaAmount(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int getMinimumSuction() {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return Integer.MAX_VALUE;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage == null ? Integer.MAX_VALUE : storage.getMinimumSuction();
    }

    @Optional.Method(modid = "Thaumcraft")
    public boolean renderExtendedTube() {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || !machine.hasRoom()) {
            return false;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft();
        return storage != null && storage.renderExtendedTube();
    }

    @Optional.Method(modid = "PneumaticCraft")
    public IAirHandler getAirHandler(ForgeDirection side) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft || !machine.hasRoom()) {
            return null;
        }
        PneumaticCraftSharedStorage storage = machine.getStoragePneumaticCraft();
        return storage != null && storage.isInterfaceValid() ? storage.getInterfaceAirHandler() : null;
    }

    @Optional.Method(modid = "PneumaticCraft")
    public void printManometerMessage(EntityPlayer player, List<String> curInfo) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft) {
            return;
        }
        PneumaticCraftSharedStorage storage = machine.getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storage != null && storage.isInterfaceValid()) {
            storage.getInterfaceAirHandler()
                .printManometerMessage(player, curInfo);
        }
    }

    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft || !machine.hasRoom()) {
            return;
        }
        PneumaticCraftSharedStorage storage = machine.getStoragePneumaticCraft();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && storage != null && storage.isInterfaceValid()) {
            storage.getInterfaceAirHandler()
                .onNeighborChange();
        }
    }
}
