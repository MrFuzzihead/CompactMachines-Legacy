package org.dave.CompactMachines.machines;

import net.minecraft.world.World;

import org.dave.CompactMachines.testutil.FakeWorld;
import org.dave.CompactMachines.utility.WorldCoords;
import org.junit.Assert;
import org.junit.Test;

/**
 * The legacy entangle registry remains the room-to-machine position lookup, but the fork now enforces one machine per
 * room. Registering a second position for a room must be rejected rather than creating a second instance.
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
    public void aSecondPositionForTheSameRoomIsRejected() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);

        Assert.assertEquals(0, registry.registerMachineTile(100, world, 1, 64, 1));
        Assert.assertEquals(-1, registry.registerMachineTile(100, world, 2, 64, 1));
        Assert.assertEquals(
            1,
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
    public void removingTheMachineEmptiesTheRoom() {
        EntangleRegistry registry = new EntangleRegistry();
        World world = worldWithDimension(0);
        registry.registerMachineTile(100, world, 1, 64, 1);

        registry.removeMachineTile(100, world, 1, 64, 1);

        Assert.assertFalse(registry.hasRemainingMachines(100));
        Assert.assertNull(registry.getMachinesForCoord(100));
    }

    @Test
    public void removingAnUnknownRoomIsSafe() {
        EntangleRegistry registry = new EntangleRegistry();

        registry.removeMachineTile(100, worldWithDimension(0), 1, 64, 1);

        Assert.assertFalse(registry.hasRemainingMachines(100));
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
