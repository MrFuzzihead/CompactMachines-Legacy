package org.dave.CompactMachines.utility;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

/**
 * Covers the coordinate history stored on the player, which is what makes the shrinking device's return trip work.
 */
public class PlayerUtilsTest {

    @Test
    public void aPlayerWithoutHistoryHasNoCoordinate() {
        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        Mockito.when(player.getEntityData())
            .thenReturn(new NBTTagCompound());

        Assert.assertEquals(-1, PlayerUtils.getPlayerCoords(player));
    }

    @Test
    public void anEmptyHistoryHasNoCoordinate() {
        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        NBTTagCompound data = new NBTTagCompound();
        data.setTag("coordHistory", new NBTTagList());
        Mockito.when(player.getEntityData())
            .thenReturn(data);

        Assert.assertEquals(-1, PlayerUtils.getPlayerCoords(player));
    }

    @Test
    public void theMostRecentHistoryEntryIsReturned() {
        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        NBTTagCompound data = new NBTTagCompound();
        NBTTagList history = new NBTTagList();
        history.appendTag(entry(3));
        history.appendTag(entry(7));
        history.appendTag(entry(11));
        data.setTag("coordHistory", history);
        Mockito.when(player.getEntityData())
            .thenReturn(data);

        Assert.assertEquals(11, PlayerUtils.getPlayerCoords(player));
    }

    @Test
    public void aSingleEntryIsReturned() {
        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        NBTTagCompound data = new NBTTagCompound();
        NBTTagList history = new NBTTagList();
        history.appendTag(entry(0));
        data.setTag("coordHistory", history);
        Mockito.when(player.getEntityData())
            .thenReturn(data);

        Assert.assertEquals(0, PlayerUtils.getPlayerCoords(player));
    }

    private static NBTTagCompound entry(int coord) {
        NBTTagCompound entry = new NBTTagCompound();
        entry.setInteger("coord", coord);
        return entry;
    }
}
