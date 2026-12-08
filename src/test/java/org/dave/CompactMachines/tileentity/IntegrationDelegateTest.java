package org.dave.CompactMachines.tileentity;

import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

public class IntegrationDelegateTest {

    private boolean originalThaumcraft;
    private boolean originalAE;
    private boolean originalOpenComputers;
    private boolean originalPneumaticCraft;

    @Before
    public void disableIntegrations() {
        originalThaumcraft = ConfigurationHandler.enableIntegrationThaumcraft;
        originalAE = ConfigurationHandler.enableIntegrationAE2;
        originalOpenComputers = ConfigurationHandler.enableIntegrationOpenComputers;
        originalPneumaticCraft = ConfigurationHandler.enableIntegrationPneumaticCraft;

        ConfigurationHandler.enableIntegrationThaumcraft = false;
        ConfigurationHandler.enableIntegrationAE2 = false;
        ConfigurationHandler.enableIntegrationOpenComputers = false;
        ConfigurationHandler.enableIntegrationPneumaticCraft = false;
    }

    @After
    public void restoreIntegrations() {
        ConfigurationHandler.enableIntegrationThaumcraft = originalThaumcraft;
        ConfigurationHandler.enableIntegrationAE2 = originalAE;
        ConfigurationHandler.enableIntegrationOpenComputers = originalOpenComputers;
        ConfigurationHandler.enableIntegrationPneumaticCraft = originalPneumaticCraft;
    }

    @Test
    public void disabledMachineIntegrationsReturnSafeDefaults() {
        TileEntityMachine machine = Mockito.mock(TileEntityMachine.class);
        machine.coords = 0;
        MachineIntegrationDelegate delegate = new MachineIntegrationDelegate(machine);

        Assert.assertNull(delegate.getGridNode(ForgeDirection.UP));
        Assert.assertFalse(new MachineEssentiaProxy(machine).isConnectable(ForgeDirection.UP));
        Assert.assertNull(new MachineEssentiaProxy(machine).getSuctionType(ForgeDirection.UP));
        Assert.assertEquals(Integer.MAX_VALUE, new MachineEssentiaProxy(machine).getMinimumSuction());
    }
}
