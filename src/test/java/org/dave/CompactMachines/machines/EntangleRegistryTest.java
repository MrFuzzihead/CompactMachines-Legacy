package org.dave.CompactMachines.machines;

import net.minecraft.world.World;

import org.dave.CompactMachines.testutil.FakeWorld;
import org.dave.CompactMachines.utility.WorldCoords;
import org.junit.Assert;
import org.junit.Test;

/**
 * The entangle registry hands out the per-room instance ids that are stored in tile-entity NBT. Re-registering the
 * same position has to return the existing id instead of leaking a second entry.
 */
public class EntangleRegistryTest {

    private static World worldWithDimension(int dimensionId) {
        return FakeWorld.withDimension(dimensionId);
    }

    @Test
    public void theFirstRegistrationGetsInstanceZero() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);

        int instance = registry.registerMachineTile(100, world, 1, 64, 1);

        Assert.assertEquals(0, instance);
        Assert.assertEquals(
            1,
            registry.getMachinesForCoord(100)
                .size());
        Assert.assertTrue(registry.hasRemainingMachines(100));
    }

    @Test
    public void reRegisteringTheSamePositionReturnsTheExistingInstance() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);

        int first = registry.registerMachineTile(100, world, 1, 64, 1);
        int second = registry.registerMachineTile(100, world, 1, 64, 1);

        Assert.assertEquals(first, second);
        Assert.assertEquals(
            1,
            registry.getMachinesForCoord(100)
                .size());
    }

    @Test
    public void eachAdditionalPositionGetsTheNextInstanceId() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);

        Assert.assertEquals(0, registry.registerMachineTile(100, world, 1, 64, 1));
        Assert.assertEquals(1, registry.registerMachineTile(100, world, 2, 64, 1));
        Assert.assertEquals(2, registry.registerMachineTile(100, world, 3, 64, 1));
        Assert.assertEquals(
            3,
            registry.getMachinesForCoord(100)
                .size());
    }

    @Test
    public void roomsAreIndependent() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);

        Assert.assertEquals(0, registry.registerMachineTile(100, world, 1, 64, 1));
        Assert.assertEquals(0, registry.registerMachineTile(200, world, 1, 64, 1));
        Assert.assertEquals(
            1,
            registry.getMachinesForCoord(100)
                .size());
        Assert.assertEquals(
            1,
            registry.getMachinesForCoord(200)
                .size());
    }

    @Test
    public void aRoomWithNoRegistrationsIsEmpty() {
        EntangleRegistry registry = new EntangleRegistry();

        Assert.assertNull(registry.getMachinesForCoord(100));
        Assert.assertFalse(registry.hasRemainingMachines(100));
    }

    @Test
    public void removingAPositionLeavesTheOthersAlone() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);
        registry.registerMachineTile(100, world, 1, 64, 1);
        registry.registerMachineTile(100, world, 2, 64, 1);

        registry.removeMachineTile(100, world, 1, 64, 1);

        Assert.assertTrue(registry.hasRemainingMachines(100));
        Assert.assertEquals(
            1,
            registry.getMachinesForCoord(100)
                .size());
        Assert.assertEquals(
            2,
            (int) registry.getMachinesForCoord(100)
                .entrySet()
                .iterator()
                .next()
                .getValue().x);
    }

    @Test
    public void removingTheLastPositionEmptiesTheRoom() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);
        registry.registerMachineTile(100, world, 1, 64, 1);

        registry.removeMachineTile(100, world, 1, 64, 1);

        Assert.assertFalse(registry.hasRemainingMachines(100));
        Assert.assertEquals(
            0,
            registry.getMachinesForCoord(100)
                .size());
    }

    @Test
    public void removingAnUnknownRoomIsSafe() {
        EntangleRegistry registry = new EntangleRegistry();

        registry.removeMachineTile(100, worldWithDimension(0), 1, 64, 1);

        Assert.assertFalse(registry.hasRemainingMachines(100));
    }

    @Test
    public void positionsInDifferentDimensionsAreNotTheSameMachine() {
        EntangleRegistry registry = new EntangleRegistry();

        Assert.assertEquals(0, registry.registerMachineTile(100, worldWithDimension(0), 1, 64, 1));
        Assert.assertEquals(1, registry.registerMachineTile(100, worldWithDimension(42), 1, 64, 1));
        Assert.assertEquals(
            2,
            registry.getMachinesForCoord(100)
                .size());
    }

    @Test
    public void clearForgetsEveryRoom() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);
        registry.registerMachineTile(100, world, 1, 64, 1);
        registry.registerMachineTile(200, world, 1, 64, 1);

        registry.clear();

        Assert.assertFalse(registry.hasRemainingMachines(100));
        Assert.assertFalse(registry.hasRemainingMachines(200));
    }

    @Test
    public void theStoredPositionCarriesTheWorldAndCoordinates() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(7);
        int instance = registry.registerMachineTile(100, world, 1, 64, 1);

        WorldCoords position = registry.getMachinesForCoord(100)
            .get(instance);

        Assert.assertEquals(7, position.dimensionId);
        Assert.assertEquals(1, position.x);
        Assert.assertEquals(64, position.y);
        Assert.assertEquals(1, position.z);
    }
}
