package org.dave.CompactMachines.reference;

import org.junit.Assert;
import org.junit.Test;

public class ReferenceIntegrationPathTest {

    @Test
    public void theWailaCallbackPathResolvesToARealMethod() throws Exception {
        int separator = Reference.WAILA_CALLBACK.lastIndexOf('.');
        String className = Reference.WAILA_CALLBACK.substring(0, separator);
        String methodName = Reference.WAILA_CALLBACK.substring(separator + 1);

        Class<?> handler = Class.forName(className);
        Assert.assertNotNull(handler.getMethod(methodName, Class.forName("mcp.mobius.waila.api.IWailaRegistrar")));
    }
}
