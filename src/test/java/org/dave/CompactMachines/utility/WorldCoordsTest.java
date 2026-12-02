package org.dave.CompactMachines.utility;

import net.minecraft.world.World;

import org.dave.CompactMachines.testutil.FakeWorld;
import org.junit.Assert;
import org.junit.Test;

/**
 * {@link WorldCoords} is the key used by the entanglement registry; equality has to include the dimension because two
 * worlds can have a block at the same coordinates.
 */
public class WorldCoordsTest {

    private static World worldWithDimension(int dimensionId) {
        return FakeWorld.withDimension(dimensionId);
    }

    @Test
    public void theConstructorCapturesTheDimensionAndPosition() {
        WorldCoords coords = new WorldCoords(worldWithDimension(7), 1, 2, 3);

        Assert.assertEquals(7, coords.dimensionId);
        Assert.assertEquals(1, coords.x);
        Assert.assertEquals(2, coords.y);
        Assert.assertEquals(3, coords.z);
    }

    @Test
    public void theOriginalWorldIsReturnedWhileItIsAvailable() {
        World world = worldWithDimension(0);
        WorldCoords coords = new WorldCoords(world, 1, 2, 3);

        Assert.assertSame(world, coords.getWorld());
    }

    @Test
    public void eventuallyEqualPositionsAreEqual() {
        WorldCoords first = new WorldCoords(worldWithDimension(0), 4, 5, 6);
        WorldCoords second = new WorldCoords(worldWithDimension(0), 4, 5, 6);

        Assert.assertEquals(first, second);
        Assert.assertEquals(first, first);
    }

    @Test
    public void positionsInDifferentDimensionsAreNotEqual() {
        WorldCoords overworld = new WorldCoords(worldWithDimension(0), 4, 5, 6);
        WorldCoords machineWorld = new WorldCoords(worldWithDimension(42), 4, 5, 6);

        Assert.assertNotEquals(overworld, machineWorld);
    }

    @Test
    public void everyCoordinateParticipatesInEquality() {
        WorldCoords base = new WorldCoords(worldWithDimension(0), 1, 2, 3);

        Assert.assertNotEquals(base, new WorldCoords(worldWithDimension(0), 2, 2, 3));
        Assert.assertNotEquals(base, new WorldCoords(worldWithDimension(0), 1, 3, 3));
        Assert.assertNotEquals(base, new WorldCoords(worldWithDimension(0), 1, 2, 4));
    }

    @Test
    public void unrelatedObjectsAreNotEqual() {
        WorldCoords coords = new WorldCoords(worldWithDimension(0), 1, 2, 3);

        Assert.assertNotEquals(coords, null);
        Assert.assertNotEquals(coords, "1,2,3");
    }
}
