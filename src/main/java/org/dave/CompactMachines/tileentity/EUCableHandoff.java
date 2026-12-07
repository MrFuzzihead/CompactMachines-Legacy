package org.dave.CompactMachines.tileentity;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.MachineSaveData;

/**
 * Directional cable-to-cable EU transit. IC2 cables have no endpoint API, so energy received from the outside is
 * offered only to the inside and vice versa, preventing the same cable network from pulling its own energy back.
 */
final class EUCableHandoff {

    private EUCableHandoff() {}

    static double capacity() {
        return ConfigurationHandler.capacityEU;
    }

    static double receiveToInside(int coord, int side, double amount) {
        MachineSaveData data = data();
        return data == null ? 0.0D : data.receiveEUToInside(coord, side, amount);
    }

    static double receiveToOutside(int coord, int side, double amount) {
        MachineSaveData data = data();
        return data == null ? 0.0D : data.receiveEUToOutside(coord, side, amount);
    }

    static double getToInside(int coord, int side) {
        MachineSaveData data = data();
        return data == null ? 0.0D : data.getEUToInside(coord, side);
    }

    static double getToOutside(int coord, int side) {
        MachineSaveData data = data();
        return data == null ? 0.0D : data.getEUToOutside(coord, side);
    }

    static double extractToInside(int coord, int side, double amount) {
        MachineSaveData data = data();
        return data == null ? 0.0D : data.extractEUToInside(coord, side, amount);
    }

    static double extractToOutside(int coord, int side, double amount) {
        MachineSaveData data = data();
        return data == null ? 0.0D : data.extractEUToOutside(coord, side, amount);
    }

    private static MachineSaveData data() {
        return CompactMachines.instance == null ? null : CompactMachines.instance.machineHandler;
    }
}
