package org.dave.CompactMachines.machines.world;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class WorldProviderMachinesTest {

    private boolean original;

    @Before
    public void rememberConfiguration() {
        original = ConfigurationHandler.doesWaterVaporize;
    }

    @After
    public void restoreConfiguration() {
        ConfigurationHandler.doesWaterVaporize = original;
    }

    @Test
    public void theWaterVaporiseFlagIsAppliedToTheProvider() {
        ConfigurationHandler.doesWaterVaporize = true;
        WorldProviderMachines provider = new WorldProviderMachines();
        provider.registerWorldChunkManager();
        Assert.assertTrue(provider.isHellWorld);

        ConfigurationHandler.doesWaterVaporize = false;
        provider.registerWorldChunkManager();
        Assert.assertFalse(provider.isHellWorld);
    }
}
