package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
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
