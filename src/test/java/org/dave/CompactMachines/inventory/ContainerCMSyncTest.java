package org.dave.CompactMachines.inventory;

import net.minecraft.inventory.ICrafting;

import org.junit.Test;
import org.mockito.Mockito;

public class ContainerCMSyncTest {

    private static final class TestContainer extends ContainerCM {
    }

    @Test
    public void unchangedProgressValuesAreNotRetransmitted() {
        TestContainer container = new TestContainer();
        ICrafting crafter = Mockito.mock(ICrafting.class);

        container.sendProgress(crafter, 40, 100);
        container.sendProgress(crafter, 40, 100);
        container.sendProgress(crafter, 40, 101);

        Mockito.verify(crafter, Mockito.times(1))
            .sendProgressBarUpdate(container, 40, 100);
        Mockito.verify(crafter, Mockito.times(1))
            .sendProgressBarUpdate(container, 40, 101);
    }

    @Test
    public void forcedProgressIsRetransmittedEvenWhenUnchanged() {
        TestContainer container = new TestContainer();
        ICrafting crafter = Mockito.mock(ICrafting.class);

        container.sendProgressNow(crafter, 34, 3);
        container.sendProgressNow(crafter, 34, 3);

        Mockito.verify(crafter, Mockito.times(2))
            .sendProgressBarUpdate(container, 34, 3);
    }

    @Test
    public void aNewCrafterReceivesTheCurrentValueAgain() {
        TestContainer container = new TestContainer();
        ICrafting first = Mockito.mock(ICrafting.class);
        ICrafting second = Mockito.mock(ICrafting.class);

        container.sendProgress(first, 31, 500);
        container.addCraftingToCrafters(second);

        // addCraftingToCrafters invokes detectAndSendChanges; the test container has no slots, so only the helper
        // cache contract is checked here.
        container.sendProgress(second, 31, 500);

        Mockito.verify(first, Mockito.times(1))
            .sendProgressBarUpdate(container, 31, 500);
        Mockito.verify(second, Mockito.times(1))
            .sendProgressBarUpdate(container, 31, 500);
    }
}
