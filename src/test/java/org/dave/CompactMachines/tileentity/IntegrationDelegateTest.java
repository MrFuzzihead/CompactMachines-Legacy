package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.integration.botania.BotaniaSharedStorage;
import org.dave.CompactMachines.integration.thaumcraft.ThaumcraftSharedStorage;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

public class IntegrationDelegateTest {

    private boolean originalBotania;
    private boolean originalThaumcraft;
    private boolean originalProjectRed;
    private boolean originalAE;
    private boolean originalOpenComputers;
    private boolean originalPneumaticCraft;

    @Before
    public void disableIntegrations() {
        originalBotania = ConfigurationHandler.enableIntegrationBotania;
        originalThaumcraft = ConfigurationHandler.enableIntegrationThaumcraft;
        originalProjectRed = ConfigurationHandler.enableIntegrationProjectRed;
        originalAE = ConfigurationHandler.enableIntegrationAE2;
        originalOpenComputers = ConfigurationHandler.enableIntegrationOpenComputers;
        originalPneumaticCraft = ConfigurationHandler.enableIntegrationPneumaticCraft;

        ConfigurationHandler.enableIntegrationBotania = false;
        ConfigurationHandler.enableIntegrationThaumcraft = false;
        ConfigurationHandler.enableIntegrationProjectRed = false;
        ConfigurationHandler.enableIntegrationAE2 = false;
        ConfigurationHandler.enableIntegrationOpenComputers = false;
        ConfigurationHandler.enableIntegrationPneumaticCraft = false;
    }

    @After
    public void restoreIntegrations() {
        ConfigurationHandler.enableIntegrationBotania = originalBotania;
        ConfigurationHandler.enableIntegrationThaumcraft = originalThaumcraft;
        ConfigurationHandler.enableIntegrationProjectRed = originalProjectRed;
        ConfigurationHandler.enableIntegrationAE2 = originalAE;
        ConfigurationHandler.enableIntegrationOpenComputers = originalOpenComputers;
        ConfigurationHandler.enableIntegrationPneumaticCraft = originalPneumaticCraft;
    }

    @Test
    public void disabledMachineIntegrationsReturnSafeDefaults() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        machine.coords = 0;
        MachineIntegrationDelegate delegate = new MachineIntegrationDelegate(machine);

        Assert.assertTrue(delegate.isFull());
        Assert.assertFalse(delegate.canConnectBundled(0));
        Assert.assertNull(delegate.getBundledSignal(0));
        Assert.assertNull(delegate.getAirHandler(ForgeDirection.UP));
        Assert.assertNull(delegate.getSuctionType(ForgeDirection.UP));
        Assert.assertEquals(Integer.MAX_VALUE, delegate.getMinimumSuction());
        Assert.assertNull(delegate.getGridNode(ForgeDirection.UP));
    }

    @Test
    public void enabledMachineIntegrationsForwardToTheirStorages() {
        ConfigurationHandler.enableIntegrationBotania = true;
        ConfigurationHandler.enableIntegrationThaumcraft = true;
        ConfigurationHandler.enableIntegrationProjectRed = true;

        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        machine.coords = 0;
        BotaniaSharedStorage botania = Mockito.mock(BotaniaSharedStorage.class);
        ThaumcraftSharedStorage thaumcraft = Mockito.mock(ThaumcraftSharedStorage.class);
        Mockito.when(machine.getStorageBotania(0))
            .thenReturn(botania);
        Mockito.when(machine.getStorageThaumcraft(Mockito.anyInt()))
            .thenReturn(thaumcraft);
        Mockito.when(botania.isFull())
            .thenReturn(false);
        Mockito.when(botania.getCurrentMana())
            .thenReturn(123);
        Mockito.when(thaumcraft.isConnectable(ForgeDirection.UP))
            .thenReturn(true);

        MachineIntegrationDelegate delegate = new MachineIntegrationDelegate(machine);

        Assert.assertFalse(delegate.isFull());
        Assert.assertEquals(123, delegate.getCurrentMana());
        Assert.assertTrue(delegate.isConnectable(ForgeDirection.UP));
        Assert.assertTrue(delegate.canConnectBundled(0));
        delegate.recieveMana(50);
        Mockito.verify(botania)
            .recieveMana(50);
    }

    @Test
    public void enabledInterfaceIntegrationsForwardToTheirStorages() {
        ConfigurationHandler.enableIntegrationBotania = true;
        ConfigurationHandler.enableIntegrationThaumcraft = true;
        ConfigurationHandler.enableIntegrationProjectRed = true;

        TileEntityInterface machine = Mockito.mock(TileEntityInterface.class);
        Mockito.when(machine.hasRoom())
            .thenReturn(true);
        BotaniaSharedStorage botania = Mockito.mock(BotaniaSharedStorage.class);
        ThaumcraftSharedStorage thaumcraft = Mockito.mock(ThaumcraftSharedStorage.class);
        Mockito.when(machine.getStorageBotania())
            .thenReturn(botania);
        Mockito.when(machine.getStorageThaumcraft())
            .thenReturn(thaumcraft);
        Mockito.when(botania.isFull())
            .thenReturn(false);
        Mockito.when(thaumcraft.canInputFrom(ForgeDirection.UP))
            .thenReturn(true);

        InterfaceIntegrationDelegate delegate = new InterfaceIntegrationDelegate(machine);

        Assert.assertFalse(delegate.isFull());
        Assert.assertTrue(delegate.canInputFrom(ForgeDirection.UP));
        Assert.assertTrue(delegate.canConnectBundled(0));
    }

    @Test
    public void disabledInterfaceIntegrationsReturnSafeDefaults() {
        TileEntityInterface machine = Mockito.mock(TileEntityInterface.class);
        Mockito.when(machine.hasRoom())
            .thenReturn(true);
        InterfaceIntegrationDelegate delegate = new InterfaceIntegrationDelegate(machine);

        Assert.assertTrue(delegate.isFull());
        Assert.assertFalse(delegate.canConnectBundled(0));
        Assert.assertNull(delegate.getBundledSignal(0));
        Assert.assertNull(delegate.node());
        Assert.assertNull(delegate.getAirHandler(ForgeDirection.UP));
        Assert.assertNull(delegate.getSuctionType(ForgeDirection.UP));
        Assert.assertEquals(Integer.MAX_VALUE, delegate.getMinimumSuction());
        Assert.assertNull(delegate.getGridNode(ForgeDirection.UP));
    }
}
