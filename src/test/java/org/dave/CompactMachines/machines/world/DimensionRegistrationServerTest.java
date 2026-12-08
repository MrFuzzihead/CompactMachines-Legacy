package org.dave.CompactMachines.machines.world;

import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.config.Configuration;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class DimensionRegistrationServerTest {

    private Configuration originalConfiguration;
    private int originalDimensionId;

    @Before
    public void rememberConfiguration() {
        DimensionRegistration.unregister();
        originalConfiguration = ConfigurationHandler.configuration;
        originalDimensionId = ConfigurationHandler.dimensionId;
    }

    @After
    public void restoreConfiguration() {
        DimensionRegistration.unregister();
        ConfigurationHandler.configuration = originalConfiguration;
        ConfigurationHandler.dimensionId = originalDimensionId;
    }

    @Test
    public void serverRegistrationGeneratesAndReusesOneDimension() throws Exception {
        ConfigurationHandler.configuration = null;
        ConfigurationHandler.dimensionId = -1;

        int first = DimensionRegistration.ensureServerDimension();
        int second = DimensionRegistration.ensureServerDimension();

        Assert.assertEquals(first, second);
        Assert.assertTrue(first > 1);
        Assert.assertTrue(DimensionManager.isDimensionRegistered(first));
        Assert.assertEquals(first, ConfigurationHandler.dimensionId);
    }
}
