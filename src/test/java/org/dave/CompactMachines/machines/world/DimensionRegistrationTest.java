package org.dave.CompactMachines.machines.world;

import net.minecraftforge.common.DimensionManager;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.junit.Assert;
import org.junit.Test;

/**
 * Dimension id validation is deliberately independent of the small 1.7.10 id ranges: EndlessIDs-compatible packs use
 * the full int dimension-id space, and only the vanilla sentinel/reserved ids need special handling.
 */
public class DimensionRegistrationTest {

    @Test
    public void vanillaReservedIdsAndThePickOneSentinelAreRejected() {
        Assert.assertFalse(DimensionRegistration.isAllowedDimensionId(-1));
        Assert.assertFalse(DimensionRegistration.isAllowedDimensionId(0));
        Assert.assertFalse(DimensionRegistration.isAllowedDimensionId(1));
    }

    @Test
    public void everyOtherIntIsAllowed() {
        Assert.assertTrue(DimensionRegistration.isAllowedDimensionId(2));
        Assert.assertTrue(DimensionRegistration.isAllowedDimensionId(-2));
        Assert.assertTrue(DimensionRegistration.isAllowedDimensionId(Integer.MIN_VALUE));
        Assert.assertTrue(DimensionRegistration.isAllowedDimensionId(Integer.MAX_VALUE));
    }

    @Test
    public void unregisteringWhenNothingWasRegisteredIsSafe() {
        DimensionRegistration.unregister();
        DimensionRegistration.unregister();
        Assert.assertNull(DimensionRegistration.getRegisteredDimensionId());
    }

    @Test
    public void anInvalidServerSuppliedIdIsRejectedWithoutGeneratingALocalAlternative() {
        Assert.assertFalse(DimensionRegistration.ensureClientDimension(0));
        Assert.assertFalse(DimensionRegistration.ensureClientDimension(-1));
        Assert.assertNull(DimensionRegistration.getRegisteredDimensionId());
    }

    @Test
    public void clientRegistrationIsIdempotentAndCanBeRemoved() {
        int dimensionId = 123456;
        try {
            Assert.assertTrue(DimensionRegistration.ensureClientDimension(dimensionId));
            Assert.assertTrue(DimensionRegistration.ensureClientDimension(dimensionId));
            Assert.assertTrue(DimensionManager.isDimensionRegistered(dimensionId));
            Assert.assertEquals(Integer.valueOf(dimensionId), DimensionRegistration.getRegisteredDimensionId());
        } finally {
            DimensionRegistration.unregister();
        }

        Assert.assertFalse(DimensionManager.isDimensionRegistered(dimensionId));
        Assert.assertNull(DimensionRegistration.getRegisteredDimensionId());
    }

    @Test
    public void providerTypeUsesTheConfiguredIdOrFallsBackToTheDimensionId() {
        int original = ConfigurationHandler.dimensionTypeId;
        try {
            ConfigurationHandler.dimensionTypeId = 144;
            Assert.assertEquals(144, DimensionRegistration.providerTypeId(123456));

            ConfigurationHandler.dimensionTypeId = -1;
            Assert.assertEquals(123456, DimensionRegistration.providerTypeId(123456));
        } finally {
            ConfigurationHandler.dimensionTypeId = original;
        }
    }

}
