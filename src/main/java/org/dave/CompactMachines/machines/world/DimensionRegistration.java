package org.dave.CompactMachines.machines.world;

import net.minecraftforge.common.DimensionManager;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.utility.LogHelper;

/**
 * Owns the machine dimension lifecycle.
 *
 * <p>
 * Dimension registration used to happen from pre-init, post-init, the integrated-server start event and the client
 * configuration packet. Those paths could register the same id twice, and a fresh client also generated its own
 * dimension instead of waiting for the server. This class is the single idempotent entry point.
 * </p>
 *
 * <p>
 * Dimension ids are ordinary 32-bit ints in 1.7.10 (EndlessIDs keeps the same dimension-id range), so this class only
 * reserves the vanilla ids {@code -1}, {@code 0} and {@code 1}; it deliberately does not impose a small upper bound.
 * </p>
 */
public final class DimensionRegistration {

    private static final int MAX_ALLOCATION_ATTEMPTS = 10_000;

    private static Integer registeredDimensionId;
    private static Integer registeredProviderType;
    private static boolean ownsRegistration;

    private DimensionRegistration() {}

    /**
     * Ensures the machine dimension exists on a logical server (dedicated or integrated). Generates and persists a
     * free id when the configured value is {@code -1}, invalid, or already occupied by another registration.
     */
    public static synchronized int ensureServerDimension() {
        int configuredId = ConfigurationHandler.dimensionId;
        int dimensionId;

        if (isAllowedDimensionId(configuredId) && isRegisteredByUs(configuredId)
            && DimensionManager.isDimensionRegistered(configuredId)) {
            dimensionId = configuredId;
        } else if (isAllowedDimensionId(configuredId) && !DimensionManager.isDimensionRegistered(configuredId)) {
            if (tryRegister(configuredId)) {
                dimensionId = configuredId;
            } else {
                dimensionId = registerNewDimension();
            }
        } else {
            if (configuredId != -1) {
                LogHelper.warn(
                    "Dimension id " + configuredId
                        + " is invalid or already registered; allocating a free machine dimension id.");
            }
            dimensionId = registerNewDimension();
        }

        if (dimensionId != configuredId) {
            ConfigurationHandler.dimensionId = dimensionId;
            ConfigurationHandler.saveConfiguration();
        }

        registeredDimensionId = dimensionId;
        ownsRegistration = true;
        LogHelper.info("Using dimension " + dimensionId + " as machine dimension.");
        return dimensionId;
    }

    /**
     * Registers the dimension id supplied by a server. This is idempotent and never generates a local alternative:
     * a remote client must use the server's id.
     */
    public static synchronized boolean ensureClientDimension(int dimensionId) {
        if (!isAllowedDimensionId(dimensionId)) {
            LogHelper.error("Server supplied an invalid machine dimension id: " + dimensionId);
            return false;
        }

        if (DimensionManager.isDimensionRegistered(dimensionId)) {
            // Idempotent for a repeated server packet, but do not claim ownership of an id registered by another
            // mod (or by an older local registration) just so we can unregister it on disconnect.
            if (registeredDimensionId == null || registeredDimensionId != dimensionId) {
                ownsRegistration = false;
            }
            registeredDimensionId = dimensionId;
            return true;
        }

        if (!tryRegister(dimensionId)) {
            LogHelper.error("Could not register the server's machine dimension id " + dimensionId + " on the client.");
            return false;
        }

        registeredDimensionId = dimensionId;
        ownsRegistration = true;
        LogHelper.info("Registered server machine dimension " + dimensionId + " on the client.");
        return true;
    }

    /**
     * Removes the dimension registered by this class, if any. Safe to call when nothing is registered.
     */
    public static synchronized void unregister() {
        if (registeredDimensionId == null) {
            return;
        }

        int dimensionId = registeredDimensionId;
        Integer providerType = registeredProviderType;
        boolean owned = ownsRegistration;
        registeredDimensionId = null;
        registeredProviderType = null;
        ownsRegistration = false;

        if (!owned) {
            return;
        }

        if (DimensionManager.isDimensionRegistered(dimensionId)) {
            DimensionManager.unregisterDimension(dimensionId);
        }

        int[] remaining = DimensionManager.unregisterProviderType(providerType == null ? dimensionId : providerType);
        if (remaining != null && remaining.length > 0) {
            LogHelper.warn(
                "Unregistering machine dimension provider type " + dimensionId
                    + " while "
                    + remaining.length
                    + " other dimension(s) still reference it.");
        }
    }

    public static synchronized Integer getRegisteredDimensionId() {
        return registeredDimensionId;
    }

    static int providerTypeId(int dimensionId) {
        return ConfigurationHandler.dimensionTypeId >= 0 ? ConfigurationHandler.dimensionTypeId : dimensionId;
    }

    static boolean isAllowedDimensionId(int dimensionId) {
        // -1 is the "pick one" config sentinel; 0/-1/1 are the vanilla overworld/nether/end ids. Every other int is
        // legal, including the full ranges used by EndlessIDs-compatible packs.
        return dimensionId != -1 && dimensionId != 0 && dimensionId != 1;
    }

    private static boolean isRegisteredByUs(int dimensionId) {
        return ownsRegistration && registeredDimensionId != null && registeredDimensionId == dimensionId;
    }

    private static int registerNewDimension() {
        int dimensionId = Math.max(2, DimensionManager.getNextFreeDimId());

        for (int attempt = 0; attempt < MAX_ALLOCATION_ATTEMPTS; attempt++, dimensionId++) {
            if (!isAllowedDimensionId(dimensionId) || DimensionManager.isDimensionRegistered(dimensionId)) {
                continue;
            }

            if (tryRegister(dimensionId)) {
                return dimensionId;
            }
        }

        throw new IllegalStateException(
            "Unable to allocate a machine dimension id after " + MAX_ALLOCATION_ATTEMPTS + " attempts");
    }

    private static boolean tryRegister(int dimensionId) {
        if (DimensionManager.isDimensionRegistered(dimensionId)) {
            return false;
        }

        int providerType = providerTypeId(dimensionId);
        if (registerProviderType(dimensionId, providerType)) {
            return true;
        }
        if (providerType != dimensionId && registerProviderType(dimensionId, dimensionId)) {
            LogHelper.warn(
                "Provider type " + providerType + " is unavailable; using dimension id " + dimensionId + " instead.");
            return true;
        }
        return false;
    }

    private static boolean registerProviderType(int dimensionId, int providerType) {
        if (!DimensionManager.registerProviderType(providerType, WorldProviderMachines.class, true)) {
            return false;
        }

        DimensionManager.registerDimension(dimensionId, providerType);
        registeredProviderType = providerType;
        return true;
    }
}
