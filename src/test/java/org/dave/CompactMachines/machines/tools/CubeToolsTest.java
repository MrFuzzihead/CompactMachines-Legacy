package org.dave.CompactMachines.machines.tools;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Covers the pure geometry used to place a machine's cube and its six interfaces. The world-dependent parts of
 * {@link CubeTools} are exercised by the in-game test mod.
 */
public class CubeToolsTest {

    private int originalCubeDistance;

    @Before
    public void rememberConfiguration() {
        originalCubeDistance = ConfigurationHandler.cubeDistance;
        ConfigurationHandler.cubeDistance = 64;
    }

    @After
    public void restoreConfiguration() {
        ConfigurationHandler.cubeDistance = originalCubeDistance;
    }

    @Test
    public void aPositionInsideTheFirstCubeMapsToCoordinateZero() {
        Assert.assertEquals(0, CubeTools.getCoordByPos(0.0D));
        Assert.assertEquals(0, CubeTools.getCoordByPos(1.0D));
        Assert.assertEquals(0, CubeTools.getCoordByPos(63.999D));
    }

    @Test
    public void theNextCubeStartsAtTheConfiguredDistance() {
        Assert.assertEquals(1, CubeTools.getCoordByPos(64.0D));
        Assert.assertEquals(1, CubeTools.getCoordByPos(127.999D));
        Assert.assertEquals(2, CubeTools.getCoordByPos(128.0D));
    }

    @Test
    public void negativeCoordinatesTruncateTowardsZero() {
        // This mirrors the (int) cast used by the production code; the game never places a cube at a negative
        // coordinate, but the helper must not throw for one.
        Assert.assertEquals(0, CubeTools.getCoordByPos(-1.0D));
        Assert.assertEquals(-1, CubeTools.getCoordByPos(-64.0D));
        Assert.assertEquals(-2, CubeTools.getCoordByPos(-128.0D));
    }

    @Test
    public void theInterfaceSitsInTheMiddleOfEveryFace() {
        int coord = 2;
        int meta = 3;
        int size = 10;

        assertPosition(CubeTools.getInterfacePosition(coord, meta, ForgeDirection.DOWN), 133, 40, 5);
        assertPosition(CubeTools.getInterfacePosition(coord, meta, ForgeDirection.UP), 133, 40 + size, 5);
        assertPosition(CubeTools.getInterfacePosition(coord, meta, ForgeDirection.NORTH), 133, 45, 0);
        assertPosition(CubeTools.getInterfacePosition(coord, meta, ForgeDirection.SOUTH), 133, 45, size);
        assertPosition(CubeTools.getInterfacePosition(coord, meta, ForgeDirection.EAST), 128 + size, 45, 5);
        assertPosition(CubeTools.getInterfacePosition(coord, meta, ForgeDirection.WEST), 128, 45, 5);
    }

    @Test
    public void theSmallestCubeUsesTheSameCenteringRule() {
        assertPosition(CubeTools.getInterfacePosition(0, 0, ForgeDirection.DOWN), 2, 40, 2);
        assertPosition(CubeTools.getInterfacePosition(0, 0, ForgeDirection.UP), 2, 44, 2);
        assertPosition(CubeTools.getInterfacePosition(0, 0, ForgeDirection.NORTH), 2, 42, 0);
        assertPosition(CubeTools.getInterfacePosition(0, 0, ForgeDirection.SOUTH), 2, 42, 4);
        assertPosition(CubeTools.getInterfacePosition(0, 0, ForgeDirection.EAST), 4, 42, 2);
        assertPosition(CubeTools.getInterfacePosition(0, 0, ForgeDirection.WEST), 0, 42, 2);
    }

    @Test
    public void theBoundingBoxCoversTheInsideOfTheCube() {
        AxisAlignedBB box = CubeTools.getBoundingBoxForCube(2, 10);

        Assert.assertEquals(2 * 64 + 1, box.minX, 0.0D);
        Assert.assertEquals(40, box.minY, 0.0D);
        Assert.assertEquals(0, box.minZ, 0.0D);
        Assert.assertEquals(2 * 64 + 10 + 1, box.maxX, 0.0D);
        Assert.assertEquals(40 + 10 + 1, box.maxY, 0.0D);
        Assert.assertEquals(10 + 1, box.maxZ, 0.0D);
    }

    @Test
    public void theBoundingBoxContainsAPointInsideAndRejectsOneOutside() {
        AxisAlignedBB box = CubeTools.getBoundingBoxForCube(0, 4);

        Assert.assertTrue(box.isVecInside(Vec3.createVectorHelper(2.0D, 42.0D, 2.0D)));
        Assert.assertFalse(box.isVecInside(Vec3.createVectorHelper(0.5D, 42.0D, 2.0D)));
        Assert.assertFalse(box.isVecInside(Vec3.createVectorHelper(2.0D, 45.5D, 2.0D)));
    }

    private static void assertPosition(Vec3 position, double x, double y, double z) {
        Assert.assertEquals(x, position.xCoord, 0.0D);
        Assert.assertEquals(y, position.yCoord, 0.0D);
        Assert.assertEquals(z, position.zCoord, 0.0D);
    }
}
