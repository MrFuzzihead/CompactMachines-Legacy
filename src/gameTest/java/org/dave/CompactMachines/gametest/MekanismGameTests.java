package org.dave.CompactMachines.gametest;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;

/** Optional in-game coverage loaded only when Mekanism is present. */
public final class MekanismGameTests {

    private MekanismGameTests() {}

    public static void check(TileEntityTunnel tunnel, WorldServer overworld, int machineX, int machineY, int machineZ) {
        TileEntity machineTile = overworld.getTileEntity(machineX, machineY, machineZ);
        if (!(machineTile instanceof TileEntityMachine)) {
            GameTestSupport.check("the Mekanism test has a machine tile", false);
            return;
        }

        TileEntityMachine machine = (TileEntityMachine) machineTile;
        Gas gas = new Gas("cm-test-gas");
        GasStack stack = new GasStack(gas, 100);

        TestGasHandler outside = new TestGasHandler(1000);
        overworld.setBlock(machineX, machineY, machineZ - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(machineX, machineY, machineZ - 1, outside);
        int inserted = tunnel.receiveGas(ForgeDirection.SOUTH, stack, false);
        GameTestSupport.check(
            "gas inserted into the tunnel reaches the outside handler",
            inserted == 100 && outside.stored == 100 && outside.lastSide == ForgeDirection.SOUTH);
        GasStack drained = tunnel.drawGas(ForgeDirection.SOUTH, 40, true);
        GameTestSupport.check(
            "gas drained through the tunnel comes from the outside handler",
            drained != null && drained.amount == 40 && outside.stored == 60);
        overworld.setBlockToAir(machineX, machineY, machineZ - 1);

        TestGasHandler inside = new TestGasHandler(1000);
        tunnel.getWorldObj()
            .setBlock(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, ModBlocks.tunnel, 0, 3);
        tunnel.getWorldObj()
            .setTileEntity(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, inside);
        int machineInserted = machine.receiveGas(ForgeDirection.NORTH, stack, false);
        GameTestSupport.check(
            "gas inserted into the machine face reaches the inside handler",
            machineInserted == 100 && inside.stored == 100 && inside.lastSide == ForgeDirection.NORTH);
        GasStack machineDrained = machine.drawGas(ForgeDirection.NORTH, 40, true);
        GameTestSupport.check(
            "gas drained through the machine face comes from the inside handler",
            machineDrained != null && machineDrained.amount == 40 && inside.stored == 60);
        tunnel.getWorldObj()
            .setBlockToAir(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
    }

    private static final class TestGasHandler extends TileEntity implements IGasHandler {

        private final int capacity;
        private int stored;
        private ForgeDirection lastSide;

        private TestGasHandler(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
            lastSide = from;
            int accepted = Math.min(stack.amount, capacity - stored);
            if (doTransfer) {
                stored += accepted;
            }
            return accepted;
        }

        @Override
        public int receiveGas(ForgeDirection from, GasStack stack) {
            return receiveGas(from, stack, true);
        }

        @Override
        public GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
            lastSide = from;
            int drained = Math.min(amount, stored);
            if (doTransfer) {
                stored -= drained;
            }
            return drained <= 0 ? null : new GasStack(new Gas("cm-test-gas"), drained);
        }

        @Override
        public GasStack drawGas(ForgeDirection from, int amount) {
            return drawGas(from, amount, true);
        }

        @Override
        public boolean canReceiveGas(ForgeDirection from, Gas gas) {
            lastSide = from;
            return stored < capacity;
        }

        @Override
        public boolean canDrawGas(ForgeDirection from, Gas gas) {
            lastSide = from;
            return stored > 0;
        }
    }
}
