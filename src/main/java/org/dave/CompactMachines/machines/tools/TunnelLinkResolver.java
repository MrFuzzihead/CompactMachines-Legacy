package org.dave.CompactMachines.machines.tools;

import java.util.Map;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.integration.item.BuildCraftPowerIntegration;
import org.dave.CompactMachines.integration.item.ItemDuctIntegration;
import org.dave.CompactMachines.integration.item.ItemPipeIntegration;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;
import org.dave.CompactMachines.utility.WorldCoords;

import cofh.api.energy.IEnergyHandler;
import cpw.mods.fml.common.Loader;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;
import mekanism.api.gas.IGasHandler;
import mrtjp.projectred.api.IBundledEmitter;
import pneumaticCraft.api.tileentity.IAirHandler;
import pneumaticCraft.api.tileentity.IPneumaticMachine;
import pneumaticCraft.api.tileentity.ISidedPneumaticMachine;
import thaumcraft.api.aspects.IEssentiaTransport;
import vazkii.botania.api.mana.IManaBlock;

/**
 * Resolves the two endpoints of a wall tunnel. The saved link is authoritative, but existing worlds may contain
 * tunnels placed before links were persisted, so a room-wall scan backfills those links on first use.
 */
public final class TunnelLinkResolver {

    private TunnelLinkResolver() {}

    public static TileEntityTunnel findTunnel(TileEntityMachine machine, int side) {
        if (machine == null || machine.coords < 0 || side < 0 || side >= 6) {
            return null;
        }

        MachineSaveData data = machineData();
        World roomWorld = roomWorld();
        if (data == null || roomWorld == null) {
            return null;
        }

        ChunkCoordinates mapped = data.getTunnel(machine.coords, side);
        if (mapped != null) {
            TileEntity tile = roomWorld.getTileEntity(mapped.posX, mapped.posY, mapped.posZ);
            if (tile instanceof TileEntityTunnel && ((TileEntityTunnel) tile).coords == machine.coords
                && ((TileEntityTunnel) tile).side == side) {
                return (TileEntityTunnel) tile;
            }
            data.removeTunnel(machine.coords, side);
        }

        return scanForTunnel(data, roomWorld, machine.coords, side);
    }

    public static IInventory getInsideInventory(TileEntityMachine machine, int side) {
        TileEntityTunnel tunnel = findTunnel(machine, side);
        if (tunnel == null || tunnel.getWorldObj() == null) {
            return null;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(side)
            .getOpposite();
        TileEntity inside = tunnel.getWorldObj()
            .getTileEntity(
                tunnel.xCoord + direction.offsetX,
                tunnel.yCoord + direction.offsetY,
                tunnel.zCoord + direction.offsetZ);
        if (inside instanceof IInventory) {
            return (IInventory) inside;
        }
        IInventory endpoint = Reference.COFH_AVAILABLE
            ? ItemDuctIntegration.asInventory(inside, ForgeDirection.getOrientation(side))
            : null;
        if (endpoint != null) {
            return endpoint;
        }
        return Loader.isModLoaded("BuildCraft|Transport")
            ? ItemPipeIntegration.asInventory(inside, ForgeDirection.getOrientation(side))
            : null;
    }

    public static IFluidHandler getInsideFluidHandler(TileEntityMachine machine, int side) {
        TileEntityTunnel tunnel = findTunnel(machine, side);
        if (tunnel == null || tunnel.getWorldObj() == null) {
            return null;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(side)
            .getOpposite();
        TileEntity inside = tunnel.getWorldObj()
            .getTileEntity(
                tunnel.xCoord + direction.offsetX,
                tunnel.yCoord + direction.offsetY,
                tunnel.zCoord + direction.offsetZ);
        return inside instanceof IFluidHandler ? (IFluidHandler) inside : null;
    }

    public static IAirHandler getInsideAirHandler(TileEntityMachine machine, int side) {
        return airHandler(getInsideTile(machine, side), ForgeDirection.getOrientation(side));
    }

    public static IAirHandler getOutsideAirHandler(TileEntityTunnel tunnel) {
        ForgeDirection side = ForgeDirection.getOrientation(tunnel.side)
            .getOpposite();
        return airHandler(getOutsideTile(tunnel), side);
    }

    @SuppressWarnings("deprecation")
    private static IAirHandler airHandler(TileEntity tile, ForgeDirection side) {
        if (tile instanceof IPneumaticMachine && ((IPneumaticMachine) tile).isConnectedTo(side)) {
            return ((IPneumaticMachine) tile).getAirHandler();
        }
        if (tile instanceof ISidedPneumaticMachine) {
            return ((ISidedPneumaticMachine) tile).getAirHandler(side);
        }
        return null;
    }

    public static IEssentiaTransport getInsideEssentiaTransport(TileEntityMachine machine, int side) {
        TileEntity inside = getInsideTile(machine, side);
        return inside instanceof IEssentiaTransport ? (IEssentiaTransport) inside : null;
    }

    public static IEssentiaTransport getOutsideEssentiaTransport(TileEntityTunnel tunnel) {
        TileEntity outside = getOutsideTile(tunnel);
        return outside instanceof IEssentiaTransport ? (IEssentiaTransport) outside : null;
    }

    public static IManaBlock getInsideManaBlock(TileEntityMachine machine, int side) {
        TileEntity inside = getInsideTile(machine, side);
        return inside instanceof IManaBlock ? (IManaBlock) inside : null;
    }

    public static IManaBlock getOutsideManaBlock(TileEntityTunnel tunnel) {
        TileEntity outside = getOutsideTile(tunnel);
        return outside instanceof IManaBlock ? (IManaBlock) outside : null;
    }

    public static IBundledEmitter getInsideBundledEmitter(TileEntityMachine machine, int side) {
        TileEntity inside = getInsideTile(machine, side);
        return inside instanceof IBundledEmitter ? (IBundledEmitter) inside : null;
    }

    public static IBundledEmitter getOutsideBundledEmitter(TileEntityTunnel tunnel) {
        TileEntity outside = getOutsideTile(tunnel);
        return outside instanceof IBundledEmitter ? (IBundledEmitter) outside : null;
    }

    public static IGasHandler getInsideGasHandler(TileEntityMachine machine, int side) {
        TileEntity inside = getInsideTile(machine, side);
        return inside instanceof IGasHandler ? (IGasHandler) inside : null;
    }

    public static IGasHandler getOutsideGasHandler(TileEntityTunnel tunnel) {
        TileEntity outside = getOutsideTile(tunnel);
        return outside instanceof IGasHandler ? (IGasHandler) outside : null;
    }

    public static IEnergySink getInsideEnergySink(TileEntityMachine machine, int side) {
        TileEntity inside = getInsideTile(machine, side);
        return inside instanceof IEnergySink ? (IEnergySink) inside : null;
    }

    public static IEnergySink getOutsideEnergySink(TileEntityTunnel tunnel) {
        TileEntity outside = getOutsideTile(tunnel);
        return outside instanceof IEnergySink ? (IEnergySink) outside : null;
    }

    public static IEnergySource getInsideEnergySource(TileEntityMachine machine, int side) {
        TileEntity inside = getInsideTile(machine, side);
        return inside instanceof IEnergySource ? (IEnergySource) inside : null;
    }

    public static IEnergySource getOutsideEnergySource(TileEntityTunnel tunnel) {
        TileEntity outside = getOutsideTile(tunnel);
        return outside instanceof IEnergySource ? (IEnergySource) outside : null;
    }

    public static TileEntity getInsideTile(TileEntityMachine machine, int side) {
        TileEntityTunnel tunnel = findTunnel(machine, side);
        return tunnel == null ? null : getInsideTile(tunnel);
    }

    public static TileEntity getInsideTile(TileEntityTunnel tunnel) {
        if (tunnel == null || tunnel.side < 0 || tunnel.side >= 6 || tunnel.getWorldObj() == null) {
            return null;
        }

        World world = tunnel.getWorldObj();
        ForgeDirection direction = ForgeDirection.getOrientation(tunnel.side)
            .getOpposite();
        int x = tunnel.xCoord + direction.offsetX;
        int y = tunnel.yCoord + direction.offsetY;
        int z = tunnel.zCoord + direction.offsetZ;
        if (!world.blockExists(x, y, z)) {
            return null;
        }
        return world.getTileEntity(x, y, z);
    }

    public static TileEntity getOutsideTile(TileEntityTunnel tunnel) {
        if (tunnel == null || tunnel.side < 0 || tunnel.side >= 6) {
            return null;
        }

        TileEntityMachine machine = findMachine(tunnel.coords);
        if (machine == null || machine.getWorldObj() == null) {
            return null;
        }

        World world = machine.getWorldObj();
        ForgeDirection direction = ForgeDirection.getOrientation(tunnel.side);
        int x = machine.xCoord + direction.offsetX;
        int y = machine.yCoord + direction.offsetY;
        int z = machine.zCoord + direction.offsetZ;
        if (!world.blockExists(x, y, z)) {
            return null;
        }
        return world.getTileEntity(x, y, z);
    }

    public static void markTunnelsComputerCraftDirty(int coords) {
        visitRoomTunnels(coords, false);
    }

    public static void detachTunnelsComputerCraftBridge(int coords) {
        visitRoomTunnels(coords, true);
    }

    private static void visitRoomTunnels(int coords, boolean detach) {
        if (coords < 0) {
            return;
        }

        MachineSaveData data = machineData();
        World world = roomWorld();
        if (data == null || world == null) {
            return;
        }

        for (int side = 0; side < 6; side++) {
            ChunkCoordinates position = data.getTunnel(coords, side);
            if (position == null || !world.blockExists(position.posX, position.posY, position.posZ)) {
                continue;
            }
            TileEntity tile = world.getTileEntity(position.posX, position.posY, position.posZ);
            if (!(tile instanceof TileEntityTunnel)) {
                continue;
            }
            TileEntityTunnel tunnel = (TileEntityTunnel) tile;
            if (detach) {
                tunnel.detachComputerCraftBridge();
            } else {
                tunnel.markComputerCraftBridgeDirty();
            }
        }
    }

    public static IEnergyHandler getInsideEnergyHandler(TileEntityMachine machine, int side) {
        TileEntityTunnel tunnel = findTunnel(machine, side);
        if (tunnel == null || tunnel.getWorldObj() == null) {
            return null;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(side)
            .getOpposite();
        TileEntity inside = tunnel.getWorldObj()
            .getTileEntity(
                tunnel.xCoord + direction.offsetX,
                tunnel.yCoord + direction.offsetY,
                tunnel.zCoord + direction.offsetZ);
        if (Loader.isModLoaded("BuildCraft|Transport")) {
            IEnergyHandler pipe = BuildCraftPowerIntegration
                .asEnergyHandler(inside, ForgeDirection.getOrientation(side));
            if (pipe != null) {
                return pipe;
            }
        }
        return inside instanceof IEnergyHandler ? (IEnergyHandler) inside : null;
    }

    public static IEnergyHandler getOutsideEnergyHandler(TileEntityTunnel tunnel) {
        if (tunnel == null || tunnel.side < 0 || tunnel.side >= 6) {
            return null;
        }

        TileEntityMachine machine = findMachine(tunnel.coords);
        if (machine == null || machine.getWorldObj() == null) {
            return null;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(tunnel.side);
        TileEntity outside = machine.getWorldObj()
            .getTileEntity(
                machine.xCoord + direction.offsetX,
                machine.yCoord + direction.offsetY,
                machine.zCoord + direction.offsetZ);
        if (Loader.isModLoaded("BuildCraft|Transport")) {
            IEnergyHandler pipe = BuildCraftPowerIntegration.asEnergyHandler(outside, direction.getOpposite());
            if (pipe != null) {
                return pipe;
            }
        }
        return outside instanceof IEnergyHandler ? (IEnergyHandler) outside : null;
    }

    public static IFluidHandler getOutsideFluidHandler(TileEntityTunnel tunnel) {
        if (tunnel == null || tunnel.side < 0 || tunnel.side >= 6) {
            return null;
        }

        TileEntityMachine machine = findMachine(tunnel.coords);
        if (machine == null || machine.getWorldObj() == null) {
            return null;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(tunnel.side);
        TileEntity outside = machine.getWorldObj()
            .getTileEntity(
                machine.xCoord + direction.offsetX,
                machine.yCoord + direction.offsetY,
                machine.zCoord + direction.offsetZ);
        return outside instanceof IFluidHandler ? (IFluidHandler) outside : null;
    }

    public static IInventory getOutsideInventory(TileEntityTunnel tunnel) {
        if (tunnel == null || tunnel.side < 0 || tunnel.side >= 6) {
            return null;
        }

        TileEntityMachine machine = findMachine(tunnel.coords);
        if (machine == null || machine.getWorldObj() == null) {
            return null;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(tunnel.side);
        TileEntity outside = machine.getWorldObj()
            .getTileEntity(
                machine.xCoord + direction.offsetX,
                machine.yCoord + direction.offsetY,
                machine.zCoord + direction.offsetZ);
        if (outside instanceof IInventory) {
            return (IInventory) outside;
        }
        IInventory endpoint = Reference.COFH_AVAILABLE
            ? ItemDuctIntegration.asInventory(outside, direction.getOpposite())
            : null;
        if (endpoint != null) {
            return endpoint;
        }
        return Loader.isModLoaded("BuildCraft|Transport")
            ? ItemPipeIntegration.asInventory(outside, direction.getOpposite())
            : null;
    }

    public static int[] accessibleLocalSlots(IInventory inventory, int side) {
        if (inventory == null) {
            return new int[0];
        }
        if (inventory instanceof ISidedInventory) {
            int[] slots = ((ISidedInventory) inventory).getAccessibleSlotsFromSide(side);
            return slots == null ? new int[0] : slots;
        }

        int[] slots = new int[inventory.getSizeInventory()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    private static TileEntityTunnel scanForTunnel(MachineSaveData data, World roomWorld, int coords, int side) {
        if (!data.hasRoomSize(coords)) {
            return null;
        }

        int size = Reference.getBoxSize(data.getRoomSize(coords));
        ChunkCoordinates origin = data.getRoomOrigin(coords);
        for (int x = origin.posX; x <= origin.posX + size; x++) {
            for (int y = origin.posY; y <= origin.posY + size; y++) {
                for (int z = origin.posZ; z <= origin.posZ + size; z++) {
                    if (x != origin.posX && x != origin.posX + size
                        && y != origin.posY
                        && y != origin.posY + size
                        && z != origin.posZ
                        && z != origin.posZ + size) {
                        continue;
                    }
                    if (roomWorld.getBlock(x, y, z) != ModBlocks.tunnel) {
                        continue;
                    }

                    TileEntity tile = roomWorld.getTileEntity(x, y, z);
                    if (tile instanceof TileEntityTunnel && ((TileEntityTunnel) tile).coords == coords
                        && ((TileEntityTunnel) tile).side == side) {
                        data.setTunnel(coords, side, x, y, z);
                        return (TileEntityTunnel) tile;
                    }
                }
            }
        }
        return null;
    }

    private static TileEntityMachine findMachine(int coords) {
        if (CompactMachines.instance == null || CompactMachines.instance.entangleRegistry == null || coords < 0) {
            return null;
        }

        Map<Integer, WorldCoords> machines = CompactMachines.instance.entangleRegistry.getMachinesForCoord(coords);
        if (machines == null || machines.isEmpty()) {
            return null;
        }

        // Multiple entangled machines can share one room. Use the lowest instance id deterministically until the
        // one-machine-per-room restriction is implemented.
        Map.Entry<Integer, WorldCoords> selected = null;
        for (Map.Entry<Integer, WorldCoords> entry : machines.entrySet()) {
            if (selected == null || entry.getKey() < selected.getKey()) {
                selected = entry;
            }
        }
        if (selected == null) {
            return null;
        }

        WorldCoords position = selected.getValue();
        World world = position.getWorld();
        if (world == null) {
            return null;
        }
        if (!world.blockExists(position.x, position.y, position.z)) {
            return null;
        }

        TileEntity tile = world.getTileEntity(position.x, position.y, position.z);
        return tile instanceof TileEntityMachine ? (TileEntityMachine) tile : null;
    }

    private static MachineSaveData machineData() {
        return CompactMachines.instance == null ? null : CompactMachines.instance.machineHandler;
    }

    private static World roomWorld() {
        if (MinecraftServer.getServer() == null) {
            return null;
        }
        return MinecraftServer.getServer()
            .worldServerForDimension(ConfigurationHandler.dimensionId);
    }
}
