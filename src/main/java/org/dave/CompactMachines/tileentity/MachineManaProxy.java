package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.machines.tools.TunnelLinkResolver;

import vazkii.botania.api.mana.IManaBlock;
import vazkii.botania.api.mana.IManaPool;
import vazkii.botania.api.mana.IManaReceiver;

/**
 * Botania mana view for the compact machine block. Botania's API has no side argument, so use the first tunneled face.
 */
final class MachineManaProxy {

    private final TileEntityMachine machine;

    MachineManaProxy(TileEntityMachine machine) {
        this.machine = machine;
    }

    private IManaBlock endpoint() {
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (TunnelLinkResolver.findTunnel(machine, direction.ordinal()) == null) {
                continue;
            }
            IManaBlock block = TunnelLinkResolver.getInsideManaBlock(machine, direction.ordinal());
            if (block != null) {
                return block;
            }
        }
        return null;
    }

    boolean isFull() {
        IManaBlock block = endpoint();
        return !(block instanceof IManaReceiver) || ((IManaReceiver) block).isFull();
    }

    void receiveMana(int mana) {
        IManaBlock block = endpoint();
        if (block instanceof IManaReceiver) {
            ((IManaReceiver) block).recieveMana(mana);
        }
    }

    boolean canReceiveManaFromBursts() {
        IManaBlock block = endpoint();
        return block instanceof IManaReceiver && ((IManaReceiver) block).canRecieveManaFromBursts();
    }

    int getCurrentMana() {
        IManaBlock block = endpoint();
        return block == null ? 0 : block.getCurrentMana();
    }

    boolean isOutputtingPower() {
        IManaBlock block = endpoint();
        return block instanceof IManaPool && ((IManaPool) block).isOutputtingPower();
    }
}
