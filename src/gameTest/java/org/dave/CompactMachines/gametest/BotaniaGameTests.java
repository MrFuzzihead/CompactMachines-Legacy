package org.dave.CompactMachines.gametest;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

import vazkii.botania.api.mana.IManaPool;

/** Optional in-game coverage loaded only when Botania is present. */
public final class BotaniaGameTests {

    private BotaniaGameTests() {}

    public static void check(TileEntityTunnel tunnel, WorldServer overworld, int machineX, int machineY, int machineZ) {
        TileEntity machineTile = overworld.getTileEntity(machineX, machineY, machineZ);
        if (!(machineTile instanceof TileEntityMachine)) {
            GameTestSupport.check("the Botania test has a machine tile", false);
            return;
        }

        TileEntityMachine machine = (TileEntityMachine) machineTile;
        TestManaPool outside = new TestManaPool(1000);
        overworld.setBlock(machineX, machineY, machineZ - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(machineX, machineY, machineZ - 1, outside);
        tunnel.recieveMana(100);
        GameTestSupport.check(
            "mana received by the tunnel reaches the outside pool",
            outside.mana == 100 && tunnel.getCurrentMana() == 100);
        overworld.setBlockToAir(machineX, machineY, machineZ - 1);

        TestManaPool inside = new TestManaPool(1000);
        tunnel.getWorldObj()
            .setBlock(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, ModBlocks.tunnel, 0, 3);
        tunnel.getWorldObj()
            .setTileEntity(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, inside);
        machine.recieveMana(100);
        GameTestSupport.check(
            "mana received by the machine face reaches the inside pool",
            inside.mana == 100 && machine.getCurrentMana() == 100);
        tunnel.getWorldObj()
            .setBlockToAir(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
    }

    private static final class TestManaPool extends TileEntity implements IManaPool {

        private final int capacity;
        private int mana;

        private TestManaPool(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public boolean isOutputtingPower() {
            return false;
        }

        @Override
        public boolean isFull() {
            return mana >= capacity;
        }

        @Override
        public void recieveMana(int amount) {
            mana = Math.min(capacity, mana + Math.max(0, amount));
        }

        @Override
        public boolean canRecieveManaFromBursts() {
            return !isFull();
        }

        @Override
        public int getCurrentMana() {
            return mana;
        }
    }
}
