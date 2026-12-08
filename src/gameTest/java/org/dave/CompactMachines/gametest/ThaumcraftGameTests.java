package org.dave.CompactMachines.gametest;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityTunnel;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;

/** Optional in-game coverage loaded only when Thaumcraft is present. */
public final class ThaumcraftGameTests {

    private ThaumcraftGameTests() {}

    public static void check(TileEntityTunnel tunnel, WorldServer overworld, int machineX, int machineY, int machineZ) {
        TileEntity machineTile = overworld.getTileEntity(machineX, machineY, machineZ);
        if (!(machineTile instanceof TileEntityMachine)) {
            GameTestSupport.check("the Thaumcraft test has a machine tile", false);
            return;
        }

        TileEntityMachine machine = (TileEntityMachine) machineTile;
        TestEssentiaTransport outside = new TestEssentiaTransport();
        overworld.setBlock(machineX, machineY, machineZ - 1, ModBlocks.tunnel, 0, 3);
        overworld.setTileEntity(machineX, machineY, machineZ - 1, outside);

        GameTestSupport
            .check("the tunnel connects to an outside essentia transport", tunnel.isConnectable(ForgeDirection.SOUTH));
        GameTestSupport.check(
            "the tunnel queries the outside transport on its interior side",
            outside.lastSide == ForgeDirection.SOUTH);
        GameTestSupport.check(
            "the tunnel exposes the outside essentia type",
            tunnel.getEssentiaType(ForgeDirection.SOUTH) == Aspect.AIR);
        GameTestSupport.check(
            "the tunnel exposes the outside essentia amount",
            tunnel.getEssentiaAmount(ForgeDirection.SOUTH) == 10);
        GameTestSupport.check(
            "the tunnel exposes the outside suction",
            tunnel.getSuctionType(ForgeDirection.SOUTH) == Aspect.AIR
                && tunnel.getSuctionAmount(ForgeDirection.SOUTH) == 32);
        GameTestSupport.check("the tunnel exposes the outside minimum suction", tunnel.getMinimumSuction() == 7);

        tunnel.setSuction(Aspect.FIRE, 12);
        GameTestSupport.check(
            "suction set through the tunnel reaches the outside transport",
            outside.suctionType == Aspect.FIRE && outside.suctionAmount == 12);
        GameTestSupport.check(
            "essentia added through the tunnel reaches the outside transport",
            tunnel.addEssentia(Aspect.AIR, 4, ForgeDirection.SOUTH) == 4 && outside.aspect == Aspect.AIR
                && outside.amount == 14
                && outside.lastSide == ForgeDirection.SOUTH);
        GameTestSupport.check(
            "essentia taken through the tunnel comes from the outside transport",
            tunnel.takeEssentia(Aspect.AIR, 3, ForgeDirection.SOUTH) == 3 && outside.amount == 11
                && outside.lastSide == ForgeDirection.SOUTH);
        GameTestSupport.check("the tunnel delegates extended-tube rendering", tunnel.renderExtendedTube());
        overworld.setBlockToAir(machineX, machineY, machineZ - 1);
        GameTestSupport.check(
            "a tunnel with no outside essentia transport reports no essentia",
            !tunnel.isConnectable(ForgeDirection.SOUTH) && tunnel.getEssentiaType(ForgeDirection.SOUTH) == null
                && tunnel.getEssentiaAmount(ForgeDirection.SOUTH) == 0);

        TestEssentiaTransport inside = new TestEssentiaTransport();
        WorldServer room = (WorldServer) tunnel.getWorldObj();
        room.setBlock(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, ModBlocks.tunnel, 0, 3);
        room.setTileEntity(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1, inside);

        GameTestSupport.check(
            "the machine face connects to an inside essentia transport",
            machine.isConnectable(ForgeDirection.NORTH));
        GameTestSupport.check(
            "the machine queries the inside transport on its outer side",
            inside.lastSide == ForgeDirection.NORTH);
        GameTestSupport.check(
            "the machine exposes the inside essentia type",
            machine.getEssentiaType(ForgeDirection.NORTH) == Aspect.AIR);
        GameTestSupport.check(
            "essentia added through the machine face reaches the inside transport",
            machine.addEssentia(Aspect.AIR, 5, ForgeDirection.NORTH) == 5 && inside.aspect == Aspect.AIR
                && inside.amount == 15
                && inside.lastSide == ForgeDirection.NORTH);
        GameTestSupport.check(
            "essentia taken through the machine face comes from the inside transport",
            machine.takeEssentia(Aspect.AIR, 2, ForgeDirection.NORTH) == 2 && inside.amount == 13
                && inside.lastSide == ForgeDirection.NORTH);
        machine.setSuction(Aspect.ENTROPY, 9);
        GameTestSupport.check(
            "suction set through the machine face reaches the inside transport",
            inside.suctionType == Aspect.ENTROPY && inside.suctionAmount == 9);
        GameTestSupport.check("the machine delegates extended-tube rendering", machine.renderExtendedTube());

        room.setBlockToAir(tunnel.xCoord, tunnel.yCoord, tunnel.zCoord + 1);
        GameTestSupport.check(
            "a machine face with no inside essentia transport reports no essentia",
            !machine.isConnectable(ForgeDirection.NORTH) && machine.getEssentiaType(ForgeDirection.NORTH) == null
                && machine.getEssentiaAmount(ForgeDirection.NORTH) == 0);
    }

    private static final class TestEssentiaTransport extends TileEntity implements IEssentiaTransport {

        private Aspect aspect = Aspect.AIR;
        private int amount = 10;
        private Aspect suctionType = Aspect.AIR;
        private int suctionAmount = 32;
        private ForgeDirection lastSide;

        @Override
        public boolean isConnectable(ForgeDirection face) {
            lastSide = face;
            return true;
        }

        @Override
        public boolean canInputFrom(ForgeDirection face) {
            lastSide = face;
            return true;
        }

        @Override
        public boolean canOutputTo(ForgeDirection face) {
            lastSide = face;
            return true;
        }

        @Override
        public void setSuction(Aspect aspect, int amount) {
            suctionType = aspect;
            suctionAmount = amount;
        }

        @Override
        public Aspect getSuctionType(ForgeDirection face) {
            lastSide = face;
            return suctionType;
        }

        @Override
        public int getSuctionAmount(ForgeDirection face) {
            lastSide = face;
            return suctionAmount;
        }

        @Override
        public int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
            lastSide = face;
            if (aspect == null || this.aspect != aspect || amount <= 0) {
                return 0;
            }
            int taken = Math.min(amount, this.amount);
            this.amount -= taken;
            return taken;
        }

        @Override
        public int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
            lastSide = face;
            if (aspect == null || amount <= 0 || (this.aspect != null && this.aspect != aspect)) {
                return 0;
            }
            int added = Math.min(amount, 64 - this.amount);
            this.aspect = aspect;
            this.amount += added;
            return added;
        }

        @Override
        public Aspect getEssentiaType(ForgeDirection face) {
            lastSide = face;
            return aspect;
        }

        @Override
        public int getEssentiaAmount(ForgeDirection face) {
            lastSide = face;
            return amount;
        }

        @Override
        public int getMinimumSuction() {
            return 7;
        }

        @Override
        public boolean renderExtendedTube() {
            return true;
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
        }
    }
}
