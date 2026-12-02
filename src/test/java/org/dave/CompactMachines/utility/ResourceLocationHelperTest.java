package org.dave.CompactMachines.utility;

import net.minecraft.util.ResourceLocation;

import org.dave.CompactMachines.reference.Reference;
import org.dave.CompactMachines.reference.Textures;
import org.junit.Assert;
import org.junit.Test;

/**
 * Resource locations are a wire format for models, GUIs and sounds; a typo only shows up as a missing texture in game.
 */
public class ResourceLocationHelperTest {

    @Test
    public void anExplicitModIdIsPreserved() {
        ResourceLocation location = ResourceLocationHelper
            .getResourceLocation("compactmachines", "textures/blocks/machine_0.png");

        Assert.assertEquals("compactmachines", location.getResourceDomain());
        Assert.assertEquals("textures/blocks/machine_0.png", location.getResourcePath());
    }

    @Test
    public void theDefaultModIdIsLowercase() {
        ResourceLocation location = ResourceLocationHelper.getResourceLocation("textures/gui/machine.png");

        Assert.assertEquals(Reference.MOD_ID.toLowerCase(), location.getResourceDomain());
        Assert.assertEquals("textures/gui/machine.png", location.getResourcePath());
    }

    @Test
    public void guiTexturesPointAtTheExpectedFiles() {
        Assert.assertEquals("compactmachines:textures/gui/machine.png", Textures.Gui.MACHINE.toString());
        Assert.assertEquals("compactmachines:textures/gui/interface.png", Textures.Gui.INTERFACE.toString());
    }

    @Test
    public void entityTexturesPointAtTheExpectedFiles() {
        Assert.assertEquals("compactmachines:textures/entities/villager.png", Textures.Entities.VILLAGER.toString());
    }
}
