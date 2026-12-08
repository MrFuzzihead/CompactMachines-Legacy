package org.dave.CompactMachines.handler;

import org.junit.Assert;
import org.junit.Test;

public class StorageKeyTest {

    @Test
    public void equalKeysCompareAndHashEqually() {
        StorageKey first = new StorageKey(7, 3, "item");
        StorageKey second = new StorageKey(7, 3, "item");

        Assert.assertEquals(first, second);
        Assert.assertEquals(first.hashCode(), second.hashCode());
        Assert.assertEquals("7|3|item", first.toString());
    }

    @Test
    public void anyComponentDifferenceMakesAKeyDifferent() {
        StorageKey base = new StorageKey(7, 3, "item");

        Assert.assertNotEquals(base, new StorageKey(8, 3, "item"));
        Assert.assertNotEquals(base, new StorageKey(7, 4, "item"));
        Assert.assertNotEquals(base, new StorageKey(7, 3, "liquid"));
    }
}
