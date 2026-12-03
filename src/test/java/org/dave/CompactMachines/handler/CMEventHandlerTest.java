package org.dave.CompactMachines.handler;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;

import org.dave.CompactMachines.testutil.FakeWorld;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import cpw.mods.fml.common.gameevent.PlayerEvent;

public class CMEventHandlerTest {

    private int originalDimensionId;
    private boolean originalAllowEnterWithoutPSD;

    @Before
    public void rememberConfiguration() {
        originalDimensionId = ConfigurationHandler.dimensionId;
        originalAllowEnterWithoutPSD = ConfigurationHandler.allowEnterWithoutPSD;
        ConfigurationHandler.dimensionId = 2;
        ConfigurationHandler.allowEnterWithoutPSD = false;
    }

    @After
    public void restoreConfiguration() {
        ConfigurationHandler.dimensionId = originalDimensionId;
        ConfigurationHandler.allowEnterWithoutPSD = originalAllowEnterWithoutPSD;
    }

    private static EntityPlayer playerWithData(NBTTagCompound data) {
        EntityPlayer player = Mockito.mock(EntityPlayer.class);
        Mockito.when(player.getEntityData())
            .thenReturn(data);
        return player;
    }

    @Test
    public void aPSDEntryConsumesTheFlagWithoutApplyingEffects() {
        NBTTagCompound data = new NBTTagCompound();
        data.setBoolean("isUsingPSD", true);
        EntityPlayer player = playerWithData(data);

        new CMEventHandler().playerChangedDimension(new PlayerEvent.PlayerChangedDimensionEvent(player, 0, 2));

        Mockito.verify(player, Mockito.never())
            .addPotionEffect(Mockito.any(PotionEffect.class));
        Assert.assertFalse(data.getBoolean("isUsingPSD"));
    }

    @Test
    public void aNonPSDEntryAppliesWitherAndNausea() {
        EntityPlayer player = playerWithData(new NBTTagCompound());

        new CMEventHandler().playerChangedDimension(new PlayerEvent.PlayerChangedDimensionEvent(player, 0, 2));

        Mockito.verify(player)
            .addPotionEffect(Mockito.argThat(effect -> effect != null && effect.getPotionID() == Potion.wither.id));
        Mockito.verify(player)
            .addPotionEffect(Mockito.argThat(effect -> effect != null && effect.getPotionID() == Potion.confusion.id));
    }

    @Test
    public void allowingNonPSDEntrySkipsTheEffects() {
        ConfigurationHandler.allowEnterWithoutPSD = true;
        EntityPlayer player = playerWithData(new NBTTagCompound());

        new CMEventHandler().playerChangedDimension(new PlayerEvent.PlayerChangedDimensionEvent(player, 0, 2));

        Mockito.verify(player, Mockito.never())
            .addPotionEffect(Mockito.any(PotionEffect.class));
    }

    @Test
    public void sleepingIsRejectedWhenRespawningIsDisabled() {
        EntityPlayer player = playerWithData(new NBTTagCompound());
        player.worldObj = FakeWorld.withDimension(2);

        PlayerSleepInBedEvent event = new PlayerSleepInBedEvent(player, 0, 64, 0);
        new CMEventHandler().playerSleepInBed(event);

        Assert.assertEquals(EntityPlayer.EnumStatus.NOT_POSSIBLE_HERE, event.result);
        Mockito.verify(player)
            .addChatMessage(Mockito.any());
    }

}
