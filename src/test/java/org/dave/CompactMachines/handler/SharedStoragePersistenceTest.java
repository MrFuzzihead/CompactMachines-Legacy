package org.dave.CompactMachines.handler;

import java.io.File;

import net.minecraft.nbt.NBTTagCompound;

import org.dave.CompactMachines.integration.AbstractBufferedStorage;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SharedStoragePersistenceTest {

    private static final class PersistentStorage extends AbstractBufferedStorage {

        private int value;

        private PersistentStorage(SharedStorageHandler handler, int coord, int side) {
            super(handler, coord, side);
        }

        @Override
        public String type() {
            return "test";
        }

        @Override
        public NBTTagCompound saveToTag() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("value", value);
            return tag;
        }

        @Override
        public void loadFromTag(NBTTagCompound tag) {
            value = tag.getInteger("value");
        }
    }

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private SharedStorageHandler newHandler(File directory) {
        SharedStorageHandler handler = new SharedStorageHandler(false, false, directory);
        handler.registerModInteraction("test", PersistentStorage::new);
        return handler;
    }

    @Test
    public void aDirtyStorageSurvivesAReopen() throws Exception {
        File directory = temporaryFolder.newFolder("storage");
        SharedStorageHandler first = newHandler(directory);
        PersistentStorage storage = (PersistentStorage) first.getStorage(4, 2, "test");
        storage.value = 42;
        storage.setDirty();
        first.save(false);

        SharedStorageHandler second = newHandler(directory);
        PersistentStorage restored = (PersistentStorage) second.getStorage(4, 2, "test");

        Assert.assertEquals(42, restored.value);
    }

    @Test
    public void removingARoomPrunesTheOnDiskEntry() throws Exception {
        File directory = temporaryFolder.newFolder("storage-remove");
        SharedStorageHandler first = newHandler(directory);
        PersistentStorage storage = (PersistentStorage) first.getStorage(4, 2, "test");
        storage.value = 42;
        storage.setDirty();
        first.save(false);

        first.removeStorages(4);
        first.save(false);

        SharedStorageHandler second = newHandler(directory);
        Assert.assertFalse(second.storageExists(4, 2, 0, "test"));
    }
}
