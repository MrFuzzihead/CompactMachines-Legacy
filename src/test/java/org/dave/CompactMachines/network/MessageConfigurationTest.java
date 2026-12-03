package org.dave.CompactMachines.network;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class MessageConfigurationTest {

    private int dimensionId;
    private int dimensionTypeId;
    private int capacityRF;
    private int capacityFluid;
    private int capacityGas;
    private int capacityMana;
    private boolean allowRespawning;

    @Before
    public void rememberConfiguration() {
        dimensionId = ConfigurationHandler.dimensionId;
        dimensionTypeId = ConfigurationHandler.dimensionTypeId;
        capacityRF = ConfigurationHandler.capacityRF;
        capacityFluid = ConfigurationHandler.capacityFluid;
        capacityGas = ConfigurationHandler.capacityGas;
        capacityMana = ConfigurationHandler.capacityMana;
        allowRespawning = ConfigurationHandler.allowRespawning;
    }

    @After
    public void restoreConfiguration() {
        ConfigurationHandler.dimensionId = dimensionId;
        ConfigurationHandler.dimensionTypeId = dimensionTypeId;
        ConfigurationHandler.capacityRF = capacityRF;
        ConfigurationHandler.capacityFluid = capacityFluid;
        ConfigurationHandler.capacityGas = capacityGas;
        ConfigurationHandler.capacityMana = capacityMana;
        ConfigurationHandler.allowRespawning = allowRespawning;
    }

    @Test
    public void configurationRoundTripsThroughThePacket() {
        ConfigurationHandler.dimensionId = 42;
        ConfigurationHandler.dimensionTypeId = 144;
        ConfigurationHandler.capacityRF = 100;
        ConfigurationHandler.capacityFluid = 200;
        ConfigurationHandler.capacityGas = 300;
        ConfigurationHandler.capacityMana = 400;
        ConfigurationHandler.allowRespawning = true;

        ByteBuf buffer = Unpooled.buffer();
        new MessageConfiguration().toBytes(buffer);

        ConfigurationHandler.dimensionId = 0;
        ConfigurationHandler.dimensionTypeId = 0;
        ConfigurationHandler.capacityRF = 0;
        ConfigurationHandler.capacityFluid = 0;
        ConfigurationHandler.capacityGas = 0;
        ConfigurationHandler.capacityMana = 0;
        ConfigurationHandler.allowRespawning = false;

        new MessageConfiguration().fromBytes(buffer);

        Assert.assertEquals(42, ConfigurationHandler.dimensionId);
        Assert.assertEquals(144, ConfigurationHandler.dimensionTypeId);
        Assert.assertEquals(100, ConfigurationHandler.capacityRF);
        Assert.assertEquals(200, ConfigurationHandler.capacityFluid);
        Assert.assertEquals(300, ConfigurationHandler.capacityGas);
        Assert.assertEquals(400, ConfigurationHandler.capacityMana);
        Assert.assertTrue(ConfigurationHandler.allowRespawning);
    }
}
