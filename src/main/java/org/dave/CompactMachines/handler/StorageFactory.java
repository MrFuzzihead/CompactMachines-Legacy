package org.dave.CompactMachines.handler;

import org.dave.CompactMachines.integration.AbstractSharedStorage;

/**
 * Creates a shared storage instance for a room face.
 *
 * <p>
 * Storage types are registered by key in {@link SharedStorageHandler}. Using a factory keeps the registry free of
 * reflection while still allowing optional integrations to be registered only when their mod is present.
 * </p>
 */
@FunctionalInterface
public interface StorageFactory {

    AbstractSharedStorage create(SharedStorageHandler handler, int coord, int side);
}
