package org.dave.CompactMachines.integration.thaumcraft.client;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import thaumcraft.api.ItemApi;
import thaumcraft.common.blocks.BlockJar;

/**
 * Resolves the liquid icon used by Thaumcraft's jar for essentia tank rendering.
 *
 * <p>
 * {@code BlockJar.iconLiquid} is a public field in Thaumcraft 4.2, so no reflection or mixin accessor is required.
 * This class is only loaded when Thaumcraft is present because the GUI only requests the icon when the Thaumcraft
 * integration has essentia to display.
 * </p>
 */
@SideOnly(Side.CLIENT)
public final class ThaumcraftEssentiaIcon {

    private ThaumcraftEssentiaIcon() {}

    public static IIcon get() {
        try {
            Block block = Block.getBlockFromItem(
                ItemApi.getBlock("blockJar", 0)
                    .getItem());
            if (block instanceof BlockJar) {
                IIcon icon = ((BlockJar) block).iconLiquid;
                if (icon != null) {
                    return icon;
                }
            }
        } catch (RuntimeException ignored) {
            // Fall through to the vanilla fallback below. This can happen when Thaumcraft is present but the jar
            // block has not been registered yet (for example during an early resource reload).
        }

        return Blocks.flowing_lava.getIcon(0, 0);
    }
}
