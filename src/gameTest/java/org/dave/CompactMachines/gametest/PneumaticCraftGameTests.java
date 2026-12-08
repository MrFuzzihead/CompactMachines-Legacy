package org.dave.CompactMachines.gametest;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

import pneumaticCraft.api.tileentity.IAirHandler;
import pneumaticCraft.api.tileentity.ISidedPneumaticMachine;

/** Optional in-game coverage loaded only when PneumaticCraft is present. */
public final class PneumaticCraftGameTests {

    private PneumaticCraftGameTests() {}

    public static void check(TileEntityTunnel tunnel, WorldServer overworld, int machineX, int machineY, int machineZ) {
        TileEntity machineTile = overworld.getTileEntity(machineX, machineY, machineZ);
        if (!(machineTile instanceof TileEntityMachine)) {
            GameTestSupport.check("the PneumaticCraft test has a machine tile", false);
            return;
        }

        TileEntityMachine machine = (TileEntityMachine) machineTile;
        TestPneumaticTile outside = new TestPneumaticTile();
        overworld.setBlock(machineX, machineY, machineZ - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(machineX, machineY, machineZ - 1, outside);
        GameTestSupport.check(
            "the tunnel exposes the outside air handler",
            tunnel.getAirHandler(ForgeDirection.UNKNOWN) == outside.handler);
        overworld.setBlockToAir(machineX, machineY, machineZ - 1);

        TestPneumaticTile inside = new TestPneumaticTile();
        tunnel.getWorldObj()
            .setBlock(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, ModBlocks.tunnel, 0, 3);
        tunnel.getWorldObj()
            .setTileEntity(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, inside);
        GameTestSupport.check(
            "the machine face exposes the inside air handler",
            machine.getAirHandler(ForgeDirection.NORTH) == inside.handler);
        tunnel.getWorldObj()
            .setBlockToAir(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
    }

    private static final class TestPneumaticTile extends TileEntity implements ISidedPneumaticMachine {

        private final TestAirHandler handler = new TestAirHandler(this);

        @Override
        public IAirHandler getAirHandler(ForgeDirection side) {
            return handler;
        }
    }

    private static final class TestAirHandler implements IAirHandler {

        private final TestPneumaticTile tile;

        private TestAirHandler(TestPneumaticTile tile) {
            this.tile = tile;
        }

        @Override
        public void updateEntityI() {}

        @Override
        public void readFromNBTI(NBTTagCompound tag) {}

        @Override
        public void writeToNBTI(NBTTagCompound tag) {}

        @Override
        public void validateI(TileEntity tile) {}

        @Override
        public void airLeak(ForgeDirection side) {}

        @Override
        public List<Pair<ForgeDirection, IAirHandler>> getConnectedPneumatics() {
            return Collections.emptyList();
        }

        @Override
        public void addAir(float amount, ForgeDirection side) {}

        @Override
        public void addAir(int amount, ForgeDirection side) {}

        @Override
        public void setVolume(float volume) {}

        @Override
        public void setVolume(int volume) {}

        @Override
        public int getVolume() {
            return 1000;
        }

        @Override
        public float getMaxPressure() {
            return 10.0F;
        }

        @Override
        public float getPressure(ForgeDirection side) {
            return 0.0F;
        }

        @Override
        public int getCurrentAir(ForgeDirection side) {
            return 0;
        }

        @Override
        public void setUpgradeSlots(int... slots) {}

        @Override
        public int[] getUpgradeSlots() {
            return new int[0];
        }

        @Override
        public int getXCoord() {
            return tile.xCoord;
        }

        @Override
        public int getYCoord() {
            return tile.yCoord;
        }

        @Override
        public int getZCoord() {
            return tile.zCoord;
        }

        @Override
        public void onNeighborChange() {}

        @Override
        public void createConnection(IAirHandler handler) {}

        @Override
        public void removeConnection(IAirHandler handler) {}

        @Override
        public void printManometerMessage(EntityPlayer player, List<String> lines) {}
    }
}
