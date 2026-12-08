package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.integration.appeng.AESharedStorage;
import org.dave.CompactMachines.integration.appeng.CMGridBlock;
import org.dave.CompactMachines.integration.opencomputers.OpenComputersSharedStorage;
import org.dave.CompactMachines.integration.thaumcraft.ThaumcraftSharedStorage;
import org.dave.CompactMachines.reference.Reference;

import appeng.api.AEApi;
import appeng.api.networking.IGridNode;
import appeng.api.util.AECableType;
import cpw.mods.fml.common.Optional;
import li.cil.oc.api.network.Node;
import thaumcraft.api.aspects.Aspect;

/**
 * Optional-mod integration half of {@link TileEntityMachine}. The tile remains the public facade required by
 * Forge's optional interface system; this class owns the AE2, ProjectRed, OpenComputers, Botania, Thaumcraft and
 * PneumaticCraft implementation details.
 */
public final class MachineIntegrationDelegate {

    private final TileEntityMachine machine;

    public MachineIntegrationDelegate(TileEntityMachine machine) {
        this.machine = machine;
    }

    public void validate() {}

    public void deinitialize() {
        if (machine.coords < 0) {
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

        }

    }

    public void initialize() {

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
                    // Existing connections or a transient grid state are harmless.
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

}
