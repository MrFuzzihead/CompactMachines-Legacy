package org.dave.CompactMachines.handler;

import java.util.concurrent.atomic.AtomicInteger;

import org.dave.CompactMachines.integration.AbstractSharedStorage;
import org.junit.Assert;
import org.junit.Test;

/**
 * The storage registry used to instantiate storage classes through reflection. It now uses an explicit factory; this
 * test pins the factory contract and the per-key caching behaviour.
 */
public class StorageFactoryTest {

    private static final class TestStorage extends AbstractSharedStorage {

        private TestStorage(SharedStorageHandler handler, int coord, int side) {
            super(handler, coord, side);
        }

        @Override
        public String type() {
            return "test";
        }
    }

    @Test
    public void aFactoryCreatesAndCachesTheStorageForItsKey() {
        SharedStorageHandler handler = new SharedStorageHandler(true);
        AtomicInteger creations = new AtomicInteger();

        handler.registerModInteraction("test", (storageHandler, coord, side) -> {
            creations.incrementAndGet();
            return new TestStorage(storageHandler, coord, side);
        });

        AbstractSharedStorage first = handler.getStorage(7, 3, "test");
        AbstractSharedStorage second = handler.getStorage(7, 3, "test");

        Assert.assertNotNull(first);
        Assert.assertSame(first, second);
        Assert.assertEquals(1, creations.get());
        Assert.assertEquals(7, first.getCoord());
        Assert.assertEquals(3, first.getSide());
        Assert.assertSame(handler, first.getHandler());
    }

    @Test
    public void anUnknownTypeDoesNotCreateAStorage() {
        SharedStorageHandler handler = new SharedStorageHandler(true);

        Assert.assertNull(handler.getStorage(7, 3, "missing"));
    }

    @Test
    public void uninitialisedRoomsAndInvalidSidesCannotCreateStorage() {
        SharedStorageHandler handler = new SharedStorageHandler(true);
        AtomicInteger creations = new AtomicInteger();
        handler.registerModInteraction("test", (storageHandler, coord, side) -> {
            creations.incrementAndGet();
            return new TestStorage(storageHandler, coord, side);
        });

        Assert.assertNull(handler.getStorage(-1, 0, "test"));
        Assert.assertNull(handler.getStorage(7, -1, "test"));
        Assert.assertNull(handler.getStorage(7, 6, "test"));
        Assert.assertTrue(
            handler.getAllStorages(-1, 0)
                .isEmpty());
        Assert.assertEquals(0, creations.get());
    }

    @Test
    public void onlyHoppingRegistrationsAreReturnedByTheHoppingLookup() {
        SharedStorageHandler handler = new SharedStorageHandler(true, false);
        handler.registerHoppingInteraction("test", TestStorage::new);
        handler.registerModInteraction("other", TestStorage::new);

        AbstractSharedStorage hopping = handler.getStorage(7, 3, "test");
        AbstractSharedStorage nonHopping = handler.getStorage(7, 3, "other");

        Assert.assertNotNull(hopping);
        Assert.assertNotNull(nonHopping);
        Assert.assertEquals(
            1,
            handler.getAllTransferStorages(7, 3)
                .size());
        Assert.assertSame(
            hopping,
            handler.getAllTransferStorages(7, 3)
                .get(0));
    }

    @Test
    public void removingARoomRemovesAllOfItsStorages() {
        SharedStorageHandler handler = new SharedStorageHandler(true, false);
        handler.registerModInteraction("test", TestStorage::new);
        Assert.assertNotNull(handler.getStorage(7, 3, "test"));

        handler.removeStorages(7);

        Assert.assertFalse(handler.storageExists(7, 3, 0, "test"));
    }

    @Test
    public void aFactoryThatReturnsNullIsTreatedAsUnavailable() {
        SharedStorageHandler handler = new SharedStorageHandler(true);
        handler.registerModInteraction("test", (storageHandler, coord, side) -> null);

        Assert.assertNull(handler.getStorage(7, 3, "test"));
    }

}
