package org.dave.CompactMachines.tileentity;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.integration.appeng.AESharedStorage;
import org.dave.CompactMachines.integration.appeng.CMGridBlock;
import org.dave.CompactMachines.integration.botania.BotaniaSharedStorage;
import org.dave.CompactMachines.integration.bundledredstone.BRSharedStorage;
import org.dave.CompactMachines.integration.opencomputers.OpenComputersSharedStorage;
import org.dave.CompactMachines.integration.pneumaticcraft.PneumaticCraftSharedStorage;
import org.dave.CompactMachines.integration.thaumcraft.ThaumcraftSharedStorage;
import org.dave.CompactMachines.machines.tools.CubeTools;
import org.dave.CompactMachines.reference.Reference;

import appeng.api.AEApi;
import appeng.api.networking.IGridNode;
import appeng.api.util.AECableType;
import cpw.mods.fml.common.Optional;
import li.cil.oc.api.network.Node;
import mrtjp.projectred.api.ProjectRedAPI;
import pneumaticCraft.api.tileentity.IAirHandler;
import thaumcraft.api.aspects.Aspect;

/**
 * Optional-mod integration half of {@link TileEntityMachine}. The tile remains the public facade required by
 * Forge's optional interface system; this class owns the AE2, ProjectRed, OpenComputers, Botania, Thaumcraft and
 * PneumaticCraft implementation details.
 */
public final class MachineIntegrationDelegate {

    private final TileEntityMachine machine;
    private Object[] airHandlers;

    public MachineIntegrationDelegate(TileEntityMachine machine) {
        this.machine = machine;
        this.airHandlers = new Object[6];
    }

    public void validate() {
        ensurePneumaticCraftHandlers();
    }

    public void deinitialize() {
        if (machine.coords < 0) {
            airHandlers = new Object[6];
            return;
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (Reference.OC_AVAILABLE) {
                OpenComputersSharedStorage storageOC = machine.getStorageOC(dir.ordinal());
                if (storageOC != null) {
                    Node node = storageOC.getNode();
                    if (node != null) {
                        node.remove();
                    }
                }
            }

            if (Reference.AE_AVAILABLE) {
                AESharedStorage storageAE = machine.getStorageAE(dir.ordinal());
                if (storageAE != null) {
                    storageAE.destroyMachineNode(machine.entangledInstance);
                }
            }

            if (Reference.PNEUMATICCRAFT_AVAILABLE) {
                PneumaticCraftSharedStorage storagePC = machine.getStoragePneumaticCraft(dir.ordinal());
                if (storagePC != null) {
                    storagePC.removeAirHandler(machine.entangledInstance);
                }
            }
        }

        airHandlers = new Object[6];
    }

    public void initialize() {
        ensurePneumaticCraftHandlers();
        if (Reference.PNEUMATICCRAFT_AVAILABLE && machine.coords >= 0) {
            onNeighborChange(
                machine.getWorldObj(),
                machine.xCoord,
                machine.yCoord,
                machine.zCoord,
                machine.xCoord,
                machine.yCoord,
                machine.zCoord);
        }

        if (machine.getWorldObj() == null || machine.getWorldObj().isRemote) {
            return;
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (Reference.OC_AVAILABLE) {
                OpenComputersSharedStorage storageOC = machine.getStorageOC(dir.ordinal());
                if (storageOC != null) {
                    Node node = storageOC.getNode();
                    if (node != null && node.network() == null) {
                        li.cil.oc.api.Network.joinOrCreateNetwork(machine);
                    }
                }
            }
        }

        if (Reference.AE_AVAILABLE) {
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                machine.getGridNode(dir);
            }
            connectMachineNodes();
        }
    }

    public void updateIncomingSignals() {
        if (!Reference.PR_AVAILABLE || !ConfigurationHandler.enableIntegrationProjectRed
            || machine.coords < 0
            || machine.getWorldObj() == null
            || machine.getWorldObj().isRemote) {
            return;
        }

        boolean needsNotify = false;
        boolean haveChanges = false;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            BRSharedStorage br = machine.getStorageBR(dir.ordinal());
            if (br == null) {
                continue;
            }

            boolean storageChanged = false;
            if (br.machineNeedsNotify) {
                needsNotify = true;
                br.machineNeedsNotify = false;
                storageChanged = true;
            }
            byte[] previous = br.machineBundledSignal;
            byte[] current = ProjectRedAPI.transmissionAPI
                .getBundledInput(machine.getWorldObj(), machine.xCoord, machine.yCoord, machine.zCoord, dir.ordinal());

            if (current != null) {
                for (int i = 0; i < current.length; i++) {
                    if (previous[i] != current[i]) {
                        haveChanges = true;
                        storageChanged = true;
                        previous[i] = current[i];
                    }
                }
            }

            if (storageChanged) {
                br.setDirty();
            }
        }

        if (haveChanges) {
            WorldServer machineWorld = MinecraftServer.getServer()
                .worldServerForDimension(ConfigurationHandler.dimensionId);
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                Vec3 pos = CubeTools.getInterfacePosition(machine.coords, machine.meta, dir);
                machineWorld.notifyBlockChange((int) pos.xCoord, (int) pos.yCoord, (int) pos.zCoord, ModBlocks.tunnel);
            }
        }

        if (needsNotify || haveChanges) {
            machine.getWorldObj()
                .notifyBlockChange(machine.xCoord, machine.yCoord, machine.zCoord, machine.blockType);
        }
    }

    public void updateDummyAirHandlers() {
        if (!Reference.PNEUMATICCRAFT_AVAILABLE) {
            return;
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (airHandlers[dir.ordinal()] != null) {
                ((IAirHandler) airHandlers[dir.ordinal()]).updateEntityI();
            }
        }
    }

    public void readSyncNBT(NBTTagCompound tag) {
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

    public void writeSyncNBT(NBTTagCompound tag) {
        if (!Reference.PNEUMATICCRAFT_AVAILABLE) {
            return;
        }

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

    @Optional.Method(modid = "appliedenergistics2")
    private void connectMachineNodes() {
        IGridNode primary = null;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            IGridNode node = machine.getGridNode(dir);
            if (node == null) {
                continue;
            }
            if (primary == null) {
                primary = node;
            } else if (primary.getGrid() != node.getGrid()) {
                try {
                    AEApi.instance()
                        .createGridConnection(primary, node);
                } catch (Exception ignored) {
                    // Existing connections or a transient grid state are harmless; the next node creation retries.
                }
            }
        }
    }

    @Optional.Method(modid = "appliedenergistics2")
    public CMGridBlock getGridBlock(ForgeDirection dir) {
        CMGridBlock gridBlock = machine.gridBlocks.get(dir.ordinal());
        if (gridBlock == null) {
            gridBlock = new CMGridBlock(machine);
            machine.gridBlocks.put(dir.ordinal(), gridBlock);
        }
        return gridBlock;
    }

    @Optional.Method(modid = "appliedenergistics2")
    public IGridNode getGridNode(ForgeDirection dir) {
        if (machine.coords < 0 || machine.getWorldObj() == null || machine.getWorldObj().isRemote) {
            return null;
        }
        if (!ConfigurationHandler.enableIntegrationAE2) {
            return null;
        }

        IGridNode gridNode = machine.gridNodes.get(dir.ordinal());
        if (gridNode == null) {
            AESharedStorage storage = machine.getStorageAE(dir.ordinal());
            if (storage == null) {
                return null;
            }
            gridNode = storage.getMachineNode(getGridBlock(dir), machine.entangledInstance);
            machine.gridNodes.put(dir.ordinal(), gridNode);
        }
        return gridNode;
    }

    @Optional.Method(modid = "appliedenergistics2")
    public AECableType getCableConnectionType(ForgeDirection dir) {
        return AECableType.DENSE;
    }

    @Optional.Method(modid = "appliedenergistics2")
    public void securityBreak() {}

    @Optional.Method(modid = "appliedenergistics2")
    public boolean prepareToMove() {
        return machine.isUpgraded;
    }

    @Optional.Method(modid = "appliedenergistics2")
    public void doneMoving() {}

    @Optional.Method(modid = "ProjRed|Transmission")
    public byte[] getBundledSignal(int dir) {
        if (!ConfigurationHandler.enableIntegrationProjectRed || machine.coords < 0 || dir < 0 || dir >= 6) {
            return null;
        }

        BRSharedStorage storage = machine.getStorageBR(dir);
        if (storage == null) {
            return null;
        }
        byte[] current = storage.interfaceBundledSignal;
        if (current == null) {
            return null;
        }

        byte[] result = new byte[current.length];
        for (int i = 0; i < current.length; i++) {
            int a = current[i] & 255;
            int b = storage.interfaceOutputtedSignal[i] & 255;
            if (b > 0) {
                continue;
            }
            result[i] = (byte) a;
        }

        if (!java.util.Arrays.equals(storage.machineOutputtedSignal, result)) {
            storage.machineOutputtedSignal = result;
            storage.setDirty();
        }
        return result;
    }

    @Optional.Method(modid = "ProjRed|Transmission")
    public boolean canConnectBundled(int side) {
        return machine.coords >= 0 && side >= 0 && side < 6 && ConfigurationHandler.enableIntegrationProjectRed;
    }

    @Optional.Method(modid = "OpenComputers")
    public Node sidedNode(ForgeDirection side) {
        if (machine.getWorldObj() == null || machine.getWorldObj().isRemote || machine.coords < 0) {
            return null;
        }
        if (!ConfigurationHandler.enableIntegrationOpenComputers) {
            return null;
        }

        OpenComputersSharedStorage storage = machine.getStorageOC(side.ordinal());
        return storage == null ? null : storage.getNode();
    }

    @Optional.Method(modid = "OpenComputers")
    public boolean canConnect(ForgeDirection side) {
        return machine.coords >= 0 && ConfigurationHandler.enableIntegrationOpenComputers;
    }

    @Optional.Method(modid = "Botania")
    public boolean isFull() {
        BotaniaSharedStorage storage = machine.getStorageBotania(0);
        return storage == null || storage.isFull();
    }

    @Optional.Method(modid = "Botania")
    public void recieveMana(int mana) {
        BotaniaSharedStorage storage = machine.getStorageBotania(0);
        if (storage != null) {
            storage.recieveMana(mana);
        }
    }

    @Optional.Method(modid = "Botania")
    public boolean canRecieveManaFromBursts() {
        BotaniaSharedStorage storage = machine.getStorageBotania(0);
        return storage != null && storage.canRecieveManaFromBursts();
    }

    @Optional.Method(modid = "Botania")
    public int getCurrentMana() {
        BotaniaSharedStorage storage = machine.getStorageBotania(0);
        return storage == null ? 0 : storage.getCurrentMana();
    }

    @Optional.Method(modid = "Botania")
    public boolean isOutputtingPower() {
        BotaniaSharedStorage storage = machine.getStorageBotania(0);
        return storage != null && storage.isOutputtingPower();
    }

    @Optional.Method(modid = "Thaumcraft")
    public boolean isConnectable(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return false;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage != null && storage.isConnectable(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public boolean canInputFrom(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return false;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage != null && storage.canInputFrom(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public boolean canOutputTo(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return false;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage != null && storage.canOutputTo(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public void setSuction(Aspect aspect, int amount) {}

    @Optional.Method(modid = "Thaumcraft")
    public Aspect getSuctionType(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return null;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage == null ? null : storage.getSuctionType(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int getSuctionAmount(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return 0;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage == null ? 0 : storage.getSuctionAmount(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return 0;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage == null ? 0 : storage.takeEssentia(aspect, amount, face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return 0;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage == null ? 0 : storage.addEssentia(aspect, amount, face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public Aspect getEssentiaType(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return null;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage == null ? null : storage.getEssentiaType(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int getEssentiaAmount(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return 0;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(face.ordinal());
        return storage == null ? 0 : storage.getEssentiaAmount(face);
    }

    @Optional.Method(modid = "Thaumcraft")
    public int getMinimumSuction() {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return Integer.MAX_VALUE;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(0);
        return storage == null ? Integer.MAX_VALUE : storage.getMinimumSuction();
    }

    @Optional.Method(modid = "Thaumcraft")
    public boolean renderExtendedTube() {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || machine.coords < 0) {
            return false;
        }
        ThaumcraftSharedStorage storage = machine.getStorageThaumcraft(0);
        return storage != null && storage.renderExtendedTube();
    }

    @Optional.Method(modid = "PneumaticCraft")
    public IAirHandler getAirHandler(ForgeDirection side) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft || machine.coords < 0 || side == null) {
            return null;
        }
        int index = side.ordinal();
        if (index < 0 || index >= airHandlers.length) {
            return null;
        }
        return (IAirHandler) airHandlers[index];
    }

    @Optional.Method(modid = "PneumaticCraft")
    public void printManometerMessage(EntityPlayer player, List<String> curInfo) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft) {
            return;
        }
        if (!Reference.PNEUMATICCRAFT_AVAILABLE || machine.coords < 0 || machine.getWorldObj() == null) {
            return;
        }

        curInfo.add(EnumChatFormatting.GREEN + "Pressures:");
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            PneumaticCraftSharedStorage storage = machine.getStoragePneumaticCraft(dir.ordinal());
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

    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        if (!ConfigurationHandler.enableIntegrationPneumaticCraft || machine.coords < 0
            || machine.getWorldObj() == null) {
            return;
        }
        if (!Reference.PNEUMATICCRAFT_AVAILABLE) {
            return;
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (airHandlers[dir.ordinal()] != null) {
                ((IAirHandler) airHandlers[dir.ordinal()]).onNeighborChange();
            }

            PneumaticCraftSharedStorage storage = machine.getStoragePneumaticCraft(dir.ordinal());
            if (storage != null) {
                storage.connectAirHandler(
                    machine.entangledInstance,
                    machine.getWorldObj()
                        .getTileEntity(
                            machine.xCoord + dir.offsetX,
                            machine.yCoord + dir.offsetY,
                            machine.zCoord + dir.offsetZ));
            }
        }
    }

    private void ensurePneumaticCraftHandlers() {
        if (!Reference.PNEUMATICCRAFT_AVAILABLE || machine.coords < 0) {
            return;
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (airHandlers[dir.ordinal()] == null) {
                PneumaticCraftSharedStorage storage = machine.getStoragePneumaticCraft(dir.ordinal());
                if (storage != null) {
                    airHandlers[dir.ordinal()] = storage.createDummyAirHandler(machine);
                }
            }
        }
    }

    private static String roundNumberTo(double value, int decimals) {
        double ret = Math.round(value * Math.pow(10, decimals)) / Math.pow(10, decimals);
        return decimals == 0 ? "" + (int) ret : "" + ret;
    }
}
