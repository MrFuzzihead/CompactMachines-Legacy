package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;

/** Sided Thaumcraft essentia view for the compact machine block. */
final class MachineEssentiaProxy {

    private final TileEntityMachine machine;

    MachineEssentiaProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    private IEssentiaTransport endpoint(ForgeDirection face) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft || face == null || face == ForgeDirection.UNKNOWN) {
            return null;
        }
        return TunnelLinkResolver.getInsideEssentiaTransport(machine, face.ordinal());
    }

    private IEssentiaTransport firstEndpoint() {
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEssentiaTransport endpoint = endpoint(direction);
            if (endpoint != null) {
                return endpoint;
            }
        }
        return null;
    }

    boolean isConnectable(ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint != null && endpoint.isConnectable(face);
    }

    boolean canInputFrom(ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint != null && endpoint.canInputFrom(face);
    }

    boolean canOutputTo(ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint != null && endpoint.canOutputTo(face);
    }

    void setSuction(Aspect aspect, int amount) {
        if (!ConfigurationHandler.enableIntegrationThaumcraft) {
            return;
        }
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            IEssentiaTransport endpoint = endpoint(direction);
            if (endpoint != null) {
                endpoint.setSuction(aspect, amount);
            }
        }
    }

    Aspect getSuctionType(ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint == null ? null : endpoint.getSuctionType(face);
    }

    int getSuctionAmount(ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint == null ? 0 : endpoint.getSuctionAmount(face);
    }

    int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint == null ? 0 : endpoint.takeEssentia(aspect, amount, face);
    }

    int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint == null ? 0 : endpoint.addEssentia(aspect, amount, face);
    }

    Aspect getEssentiaType(ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint == null ? null : endpoint.getEssentiaType(face);
    }

    int getEssentiaAmount(ForgeDirection face) {
        IEssentiaTransport endpoint = endpoint(face);
        return endpoint == null ? 0 : endpoint.getEssentiaAmount(face);
    }

    int getMinimumSuction() {
        IEssentiaTransport endpoint = firstEndpoint();
        return endpoint == null ? Integer.MAX_VALUE : endpoint.getMinimumSuction();
    }

    boolean renderExtendedTube() {
        IEssentiaTransport endpoint = firstEndpoint();
        return endpoint != null && endpoint.renderExtendedTube();
    }
}
