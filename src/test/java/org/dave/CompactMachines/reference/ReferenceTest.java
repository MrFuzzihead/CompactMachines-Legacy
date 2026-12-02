package org.dave.CompactMachines.reference;

import org.dave.CompactMachines.Tags;
import org.junit.Assert;
import org.junit.Test;

/**
 * Covers the metadata-to-room-size table that is shared by cube generation, teleportation and the interface layout.
 */
public class ReferenceTest {

    @Test
    public void negativeAndZeroMetadataUseTheSmallestRoom() {
        Assert.assertEquals(4, Reference.getBoxSize(-100));
        Assert.assertEquals(4, Reference.getBoxSize(-1));
        Assert.assertEquals(4, Reference.getBoxSize(0));
    }

    @Test
    public void eachMachineMetaHasItsDocumentedSize() {
        Assert.assertEquals(6, Reference.getBoxSize(1));
        Assert.assertEquals(8, Reference.getBoxSize(2));
        Assert.assertEquals(10, Reference.getBoxSize(3));
        Assert.assertEquals(12, Reference.getBoxSize(4));
    }

    @Test
    public void metadataAboveTheLastUpgradeUsesTheLargestRoom() {
        Assert.assertEquals(14, Reference.getBoxSize(5));
        Assert.assertEquals(14, Reference.getBoxSize(6));
        Assert.assertEquals(14, Reference.getBoxSize(Integer.MAX_VALUE));
    }

    @Test
    public void metadataIsConsistent() {
        Assert.assertEquals("CompactMachines", Reference.MOD_ID);
        Assert.assertEquals("Compact Machines", Reference.MOD_NAME);
        Assert.assertFalse(Tags.VERSION.isEmpty());
        Assert.assertEquals(Tags.VERSION, Reference.VERSION);
        Assert.assertNotNull(Reference.CLIENT_PROXY_CLASS);
        Assert.assertNotNull(Reference.SERVER_PROXY_CLASS);
        Assert.assertNotNull(Reference.GUI_FACTORY_CLASS);
    }
}
