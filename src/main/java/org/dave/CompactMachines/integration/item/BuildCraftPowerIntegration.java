package org.dave.CompactMachines.integration.item;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import buildcraft.api.transport.IPipeTile;
import buildcraft.transport.Pipe;
import buildcraft.transport.PipeTransportPower;
import cofh.api.energy.IEnergyHandler;

/**
 * Optional RF sink adapter for BuildCraft kinesis pipes. A stone/conductive pipe's TileGenericPipe exposes
 * IEnergyHandler, but its handler reports zero because the pipe itself is not an energy handler. Inject through the
 * power transport so the connected BuildCraft grid can route the energy.
 */
public final class BuildCraftPowerIntegration {

    private BuildCraftPowerIntegration() {}

    public static IEnergyHandler asEnergyHandler(TileEntity tileEntity, ForgeDirection from) {
        if (!(tileEntity instanceof IPipeTile)) {
            return null;
        }

        IPipeTile pipeTile = (IPipeTile) tileEntity;
        if (pipeTile.getPipeType() != IPipeTile.PipeType.POWER || !(pipeTile.getPipe() instanceof Pipe)) {
            return null;
        }

        Object transport = ((Pipe<?>) pipeTile.getPipe()).transport;
        if (!(transport instanceof PipeTransportPower)) {
            return null;
        }

        return new PowerHandler((PipeTransportPower) transport);
    }

    private static final class PowerHandler implements IEnergyHandler {

        private final PipeTransportPower transport;

        private PowerHandler(PipeTransportPower transport) {
            this.transport = transport;
        }

        @Override
        public boolean canConnectEnergy(ForgeDirection from) {
            return true;
        }

        @Override
        public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
            if (maxReceive <= 0) {
                return 0;
            }
            if (simulate) {
                return maxReceive;
            }
            return (int) transport.receiveEnergy(from, maxReceive);
        }

        @Override
        public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored(ForgeDirection from) {
            return 0;
        }

        @Override
        public int getMaxEnergyStored(ForgeDirection from) {
            return 0;
        }
    }
}
