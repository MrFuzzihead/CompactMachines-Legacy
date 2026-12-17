package org.dave.CompactMachines.handler;

import java.util.HashMap;
import java.util.Map;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

public class ConfigurationHandlerComputerCraftTest {

    private Configuration originalConfiguration;
    private boolean originalEnabled;
    private Map<String, Boolean> booleanOverrides;

    @Before
    public void rememberConfiguration() {
        originalConfiguration = ConfigurationHandler.configuration;
        originalEnabled = ConfigurationHandler.enableIntegrationComputerCraft;
        booleanOverrides = new HashMap<String, Boolean>();
    }

    @After
    public void restoreConfiguration() {
        ConfigurationHandler.configuration = originalConfiguration;
        ConfigurationHandler.enableIntegrationComputerCraft = originalEnabled;
    }

    @Test
    public void computerCraftIntegrationDefaultsToEnabledAndReadsDisabled() {
        Configuration configuration = Mockito.mock(Configuration.class, this::answerConfig);
        ConfigurationHandler.configuration = configuration;

        ConfigurationHandler.reload();
        Assert.assertTrue(ConfigurationHandler.enableIntegrationComputerCraft);

        booleanOverrides.put("ComputerCraft", Boolean.FALSE);
        ConfigurationHandler.reload();
        Assert.assertFalse(ConfigurationHandler.enableIntegrationComputerCraft);
    }

    private Object answerConfig(InvocationOnMock invocation) {
        String method = invocation.getMethod()
            .getName();
        Object[] args = invocation.getArguments();
        if ("getBoolean".equals(method)) {
            String name = (String) args[0];
            Boolean override = booleanOverrides.get(name);
            return override != null ? override : args[2];
        }
        if ("getInt".equals(method)) {
            return args[2];
        }
        if ("getString".equals(method)) {
            return args[2];
        }
        if ("get".equals(method)) {
            return Mockito.mock(Property.class);
        }
        if ("hasChanged".equals(method)) {
            return Boolean.FALSE;
        }
        return null;
    }
}
