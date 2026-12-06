package org.dave.CompactMachines.handler;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.world.WorldEvent.Load;
import net.minecraftforge.event.world.WorldEvent.Save;

import org.dave.CompactMachines.integration.AbstractBufferedStorage;
import org.dave.CompactMachines.integration.AbstractHoppingStorage;
import org.dave.CompactMachines.integration.AbstractSharedStorage;
import org.dave.CompactMachines.integration.appeng.AESharedStorage;
import org.dave.CompactMachines.integration.botania.BotaniaSharedStorage;
import org.dave.CompactMachines.integration.bundledredstone.BRSharedStorage;
import org.dave.CompactMachines.integration.fluid.FluidSharedStorage;
import org.dave.CompactMachines.integration.gas.GasSharedStorage;
import org.dave.CompactMachines.integration.ic2.EUSharedStorage;
import org.dave.CompactMachines.integration.item.ItemSharedStorage;
import org.dave.CompactMachines.integration.opencomputers.OpenComputersSharedStorage;
import org.dave.CompactMachines.integration.pneumaticcraft.PneumaticCraftSharedStorage;
import org.dave.CompactMachines.integration.redstoneflux.FluxSharedStorage;
import org.dave.CompactMachines.integration.thaumcraft.ThaumcraftSharedStorage;
import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.utility.LogHelper;

import com.google.common.collect.Lists;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class SharedStorageHandler {

    private static final int SIDE_COUNT = 6;

    private static SharedStorageHandler serverStorageHandler;
    private static SharedStorageHandler clientStorageHandler;

    private Map<StorageKey, AbstractSharedStorage> storageMap;
    private Map<String, List<AbstractSharedStorage>> storageList;
    private Map<String, StorageFactory> factoryMap;
    private Set<String> hoppingTypes;

    public final boolean client;

    private File saveDir;
    private File[] saveFiles;
    private int saveTo;

    private List<AbstractSharedStorage> dirtyStorage;
    private NBTTagCompound saveTag;
    private boolean saveTagDirty;

    public static SharedStorageHandler instance(boolean client) {
        return client ? clientStorageHandler : serverStorageHandler;
    }

    public SharedStorageHandler(boolean client) {
        this(client, true);
    }

    SharedStorageHandler(boolean client, boolean registerDefaults) {
        this(client, registerDefaults, null);
    }

    SharedStorageHandler(boolean client, boolean registerDefaults, File directory) {
        this.client = client;
        this.saveDir = directory;

        storageMap = Collections.synchronizedMap(new HashMap<StorageKey, AbstractSharedStorage>());
        storageList = Collections.synchronizedMap(new HashMap<String, List<AbstractSharedStorage>>());
        dirtyStorage = Collections.synchronizedList(new LinkedList<AbstractSharedStorage>());
        factoryMap = Collections.synchronizedMap(new HashMap<String, StorageFactory>());
        hoppingTypes = new HashSet<String>();

        if (registerDefaults) {
            registerDefaultInteractions();
        }

        if (!client) {
            load();
        }
    }

    private void registerDefaultInteractions() {
        registerHoppingInteraction("item", ItemSharedStorage::new);
        registerHoppingInteraction("liquid", FluidSharedStorage::new);
        if (Reference.COFH_AVAILABLE) {
            registerHoppingInteraction("flux", FluxSharedStorage::new);
        }

        if (Reference.IC2_AVAILABLE) {
            registerHoppingInteraction("eu", EUSharedStorage::new);
        }

        if (Reference.MEK_AVAILABLE) {
            registerHoppingInteraction("gas", GasSharedStorage::new);
        }

        if (Reference.AE_AVAILABLE) {
            registerModInteraction("appeng", AESharedStorage::new);
        }

        if (Reference.PR_AVAILABLE) {
            registerModInteraction("bundledRedstone", BRSharedStorage::new);
        }

        if (Reference.OC_AVAILABLE) {
            registerModInteraction("OpenComputers", OpenComputersSharedStorage::new);
        }

        if (Reference.BOTANIA_AVAILABLE) {
            registerModInteraction("botania", BotaniaSharedStorage::new);
        }

        if (Reference.THAUMCRAFT_AVAILABLE) {
            registerHoppingInteraction("thaumcraft", ThaumcraftSharedStorage::new);
        }

        if (Reference.PNEUMATICCRAFT_AVAILABLE) {
            registerModInteraction("PneumaticCraft", PneumaticCraftSharedStorage::new);
        }
    }

    public void registerModInteraction(String key, StorageFactory factory) {
        registerModInteraction(key, factory, false);
    }

    public void registerHoppingInteraction(String key, StorageFactory factory) {
        registerModInteraction(key, factory, true);
    }

    private void registerModInteraction(String key, StorageFactory factory, boolean hopping) {
        if (storageList.containsKey(key)) {
            LogHelper.error("Double registration of abstract storage: " + key);
            return;
        }

        storageList.put(key, new ArrayList<AbstractSharedStorage>());
        factoryMap.put(key, factory);
        if (hopping) {
            hoppingTypes.add(key);
        }
    }

    public void requestSave(AbstractSharedStorage storage) {
        dirtyStorage.add(storage);
    }

    public static void reloadStorageHandler(boolean client) {
        SharedStorageHandler newHandler = new SharedStorageHandler(client);
        if (client) {
            clientStorageHandler = newHandler;
        } else {
            serverStorageHandler = newHandler;
        }
    }

    public void setHoppingMode(int coord, int side, String type, int hoppingMode) {
        AbstractSharedStorage storage = getStorage(coord, side, type);
        if (storage instanceof AbstractHoppingStorage) {
            ((AbstractHoppingStorage) storage).setHoppingMode(hoppingMode);
            ((AbstractHoppingStorage) storage).setDirty();
        }
    }

    public void setHoppingModeForAll(int coord, int side, int hoppingMode) {
        for (String key : storageList.keySet()) {
            setHoppingMode(coord, side, key, hoppingMode);
        }
    }

    public boolean storageExists(int coord, int side, int entangledInstance, String type) {
        if (!isValidLocation(coord, side) || type == null) {
            return false;
        }

        return storageMap.containsKey(new StorageKey(coord, side, type));
    }

    public List<AbstractSharedStorage> getAllStorages(int coord, int side) {
        if (!isValidLocation(coord, side)) {
            return Collections.emptyList();
        }

        List<AbstractSharedStorage> result = Lists.newArrayList();
        for (String key : storageList.keySet()) {
            AbstractSharedStorage storage = getStorage(coord, side, key);
            if (storage != null) {
                result.add(storage);
            }
        }

        return result;
    }

    /**
     * Returns only the storage types that can hop items/fluids/gas/RF/essentia. The tile update loops must not create
     * AE/OC/Botania/PneumaticCraft/BR storages every tick just to discover that they are not hoppers.
     */
    public List<AbstractSharedStorage> getAllHoppingStorages(int coord, int side) {
        if (!isValidLocation(coord, side) || hoppingTypes.isEmpty()) {
            return Collections.emptyList();
        }

        List<AbstractSharedStorage> result = Lists.newArrayList();
        for (String type : hoppingTypes) {
            AbstractSharedStorage storage = getStorage(coord, side, type);
            if (storage != null) {
                result.add(storage);
            }
        }

        return result;
    }

    /**
     * Removes every storage belonging to a deleted room and prunes the corresponding save-data keys.
     */
    public void removeStorages(int coord) {
        if (coord < 0) {
            return;
        }

        synchronized (storageMap) {
            Iterator<Map.Entry<StorageKey, AbstractSharedStorage>> iterator = storageMap.entrySet()
                .iterator();
            while (iterator.hasNext()) {
                Map.Entry<StorageKey, AbstractSharedStorage> entry = iterator.next();
                StorageKey key = entry.getKey();
                if (key.coord != coord) {
                    continue;
                }

                AbstractSharedStorage storage = entry.getValue();
                List<AbstractSharedStorage> storages = storageList.get(key.type);
                if (storages != null) {
                    storages.remove(storage);
                }
                if (saveTag != null) {
                    saveTag.removeTag(key.toString());
                }
                dirtyStorage.remove(storage);
                iterator.remove();
            }
        }
        saveTagDirty = true;
    }

    public AbstractSharedStorage getStorage(int coord, int side, String type) {
        return getStorage(coord, side, 0, type);
    }

    public AbstractSharedStorage getStorage(int coord, int side, int entangledInstance, String type) {
        if (!isValidLocation(coord, side) || type == null) {
            return null;
        }

        StorageKey key = new StorageKey(coord, side, type);
        String saveKey = key.toString();

        AbstractSharedStorage storage = storageMap.get(key);
        if (storage == null) {
            StorageFactory factory = factoryMap.get(type);
            if (factory == null) {
                return null;
            }

            try {
                storage = factory.create(this, coord, side);
            } catch (RuntimeException e) {
                LogHelper.error("Could not create storage of type '" + type + "' for " + saveKey + ": " + e);
                return null;
            }

            if (storage == null) {
                LogHelper.error("Storage factory for type '" + type + "' returned null for " + saveKey);
                return null;
            }

            if (!client && saveTag.hasKey(saveKey) && storage instanceof AbstractBufferedStorage) {
                ((AbstractBufferedStorage) storage).loadFromTag(saveTag.getCompoundTag(saveKey));
            }

            storageMap.put(key, storage);
            storageList.get(type)
                .add(storage);
        }

        return storage;
    }

    private static boolean isValidLocation(int coord, int side) {
        // Room coordinates are non-negative (the first room is 0) and every machine face is 0..5. Rejecting
        // anything else keeps uninitialised tiles and unvalidated network messages from creating global -1 /
        // arbitrary-side storage entries. Dimension/coordinate ranges themselves remain unrestricted for
        // EndlessIDs-compatible worlds; this is a logical room id, not a block/item/dimension id.
        return coord >= 0 && side >= 0 && side < SIDE_COUNT;
    }

    private void load() {
        if (saveDir == null) {
            saveDir = new File(DimensionManager.getCurrentSaveRootDirectory(), Reference.MOD_ID);
        }
        try {
            if (!saveDir.exists()) {
                saveDir.mkdirs();
            }

            saveFiles = new File[] { new File(saveDir, "data1.dat"), new File(saveDir, "data2.dat"),
                new File(saveDir, "lock.dat") };

            if (saveFiles[2].exists() && saveFiles[2].length() > 0) {
                FileInputStream fin = new FileInputStream(saveFiles[2]);
                saveTo = fin.read() ^ 1;
                fin.close();

                if (saveFiles[saveTo ^ 1].exists()) {
                    DataInputStream din = new DataInputStream(new FileInputStream(saveFiles[saveTo ^ 1]));
                    saveTag = CompressedStreamTools.readCompressed(din);
                    din.close();
                } else {
                    saveTag = new NBTTagCompound();
                }
            } else {
                saveTag = new NBTTagCompound();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    void save(boolean force) {
        if (saveFiles == null || saveTag == null) {
            LogHelper.error("Shared storage save requested before the storage files were loaded.");
            return;
        }

        List<AbstractSharedStorage> toSave;
        synchronized (dirtyStorage) {
            if (dirtyStorage.isEmpty() && !force && !saveTagDirty) {
                return;
            }
            toSave = new ArrayList<AbstractSharedStorage>(dirtyStorage);
        }

        File saveFile = saveFiles[saveTo];
        File tempFile = new File(saveFile.getParentFile(), saveFile.getName() + ".tmp");
        try {
            for (AbstractSharedStorage storage : toSave) {
                String key = storage.coord + "|" + storage.side + "|" + storage.type();
                saveTag.setTag(key, ((AbstractBufferedStorage) storage).saveToTag());
            }

            // Write a complete generation first. Only after both the data file and its lock marker are durable do we
            // mark storages clean; the old code cleared the dirty list before writing and could lose a save on I/O
            // failure.
            try (DataOutputStream dout = new DataOutputStream(new FileOutputStream(tempFile))) {
                CompressedStreamTools.writeCompressed(saveTag, dout);
            }

            try {
                Files.move(
                    tempFile.toPath(),
                    saveFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempFile.toPath(), saveFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            try (FileOutputStream fout = new FileOutputStream(saveFiles[2])) {
                fout.write(saveTo);
            }

            saveTo ^= 1;
            synchronized (dirtyStorage) {
                for (AbstractSharedStorage storage : toSave) {
                    ((AbstractBufferedStorage) storage).setClean();
                }
                dirtyStorage.removeAll(toSave);
            }
            saveTagDirty = false;
        } catch (Exception e) {
            // Keep the dirty entries so the next world save retries. The previous generation remains valid because
            // the data file is replaced atomically.
            tempFile.delete();
            LogHelper.error("Could not save shared storage: " + e);
        }
    }

    public static class SharedStorageSaveHandler {

        @SubscribeEvent
        public void onWorldLoad(Load event) {
            if (event.world.isRemote) {
                reloadStorageHandler(true);
            }
        }

        @SubscribeEvent
        public void onWorldSave(Save event) {
            if (!event.world.isRemote && instance(false) != null) {
                instance(false).save(false);
            }
        }
    }
}
