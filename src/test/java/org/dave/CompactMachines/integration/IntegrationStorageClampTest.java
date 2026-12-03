package org.dave.CompactMachines.integration;

import net.minecraft.nbt.NBTTagCompound;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.handler.SharedStorageHandler;
import org.dave.CompactMachines.integration.botania.BotaniaSharedStorage;
import org.dave.CompactMachines.integration.redstoneflux.FluxSharedStorage;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class IntegrationStorageClampTest {

    private int originalCapacityRF;
    private int originalCapacityMana;
    private boolean originalBotaniaEnabled;

    @Before
    public void rememberConfiguration() {
        originalCapacityRF = ConfigurationHandler.capacityRF;
        originalCapacityMana = ConfigurationHandler.capacityMana;
        originalBotaniaEnabled = ConfigurationHandler.enableIntegrationBotania;
        ConfigurationHandler.capacityRF = 100;
        ConfigurationHandler.capacityMana = 100;
        ConfigurationHandler.enableIntegrationBotania = true;
    }

    @After
    public void restoreConfiguration() {
        ConfigurationHandler.capacityRF = originalCapacityRF;
        ConfigurationHandler.capacityMana = originalCapacityMana;
        ConfigurationHandler.enableIntegrationBotania = originalBotaniaEnabled;
    }

    @Test
    public void fluxLoadsClampAndTransfersNeverGoNegative() {
        SharedStorageHandler handler = new SharedStorageHandler(true);
        FluxSharedStorage storage = new FluxSharedStorage(handler, 0, 0);

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Energy", 500);
        storage.loadFromTag(tag);
        Assert.assertEquals(100, storage.getEnergyStored());

        Assert.assertEquals(0, storage.receiveEnergy(50, false));
        Assert.assertEquals(100, storage.extractEnergy(500, false));
        Assert.assertEquals(0, storage.getEnergyStored());
        Assert.assertEquals(0, storage.extractEnergy(-10, false));
        Assert.assertEquals(0, storage.receiveEnergy(-10, false));
    }

    @Test
    public void botaniaLoadsClampAndIgnoresNegativeOrOverflowMana() {
        SharedStorageHandler handler = new SharedStorageHandler(true);
        BotaniaSharedStorage storage = new BotaniaSharedStorage(handler, 0, 0);

        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("mana", 500);
        storage.loadFromTag(tag);
        Assert.assertEquals(100, storage.getCurrentMana());

        storage.recieveMana(50);
        Assert.assertEquals(100, storage.getCurrentMana());
        storage.recieveMana(-10);
        Assert.assertEquals(100, storage.getCurrentMana());
    }
}
