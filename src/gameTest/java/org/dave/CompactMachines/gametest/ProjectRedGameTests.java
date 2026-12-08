package org.dave.CompactMachines.gametest;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

import mrtjp.projectred.api.IBundledTile;

/** Optional in-game coverage loaded only when ProjectRed Transmission is present. */
public final class ProjectRedGameTests {

    private ProjectRedGameTests() {}

    public static void check(TileEntityTunnel tunnel, WorldServer overworld, int machineX, int machineY, int machineZ) {
        TileEntity machineTile = overworld.getTileEntity(machineX, machineY, machineZ);
        if (!(machineTile instanceof TileEntityMachine)) {
            GameTestSupport.check("the ProjectRed test has a machine tile", false);
            return;
        }

        TileEntityMachine machine = (TileEntityMachine) machineTile;
        TestBundledTile outside = new TestBundledTile();
        outside.signal[3] = 9;
        overworld.setBlock(machineX, machineY, machineZ - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(machineX, machineY, machineZ - 1, outside);
        byte[] outsideSignal = tunnel.getBundledSignal(2);
        GameTestSupport.check(
            "bundled redstone received by the tunnel comes from the outside emitter",
            outsideSignal != null && outsideSignal[3] == 9 && tunnel.canConnectBundled(2));
        overworld.setBlockToAir(machineX, machineY, machineZ - 1);

        TestBundledTile inside = new TestBundledTile();
        inside.signal[5] = 7;
        tunnel.getWorldObj()
            .setBlock(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, ModBlocks.tunnel, 0, 3);
        tunnel.getWorldObj()
            .setTileEntity(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, inside);
        byte[] insideSignal = machine.getBundledSignal(2);
        GameTestSupport.check(
            "bundled redstone received by the machine face comes from the inside emitter",
            insideSignal != null && insideSignal[5] == 7 && machine.canConnectBundled(2));
        tunnel.getWorldObj()
            .setBlockToAir(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
    }

    private static final class TestBundledTile extends TileEntity implements IBundledTile {

        private final byte[] signal = new byte[16];

        @Override
        public byte[] getBundledSignal(int side) {
            return signal;
        }

        @Override
        public boolean canConnectBundled(int side) {
            return true;
        }
    }
}
