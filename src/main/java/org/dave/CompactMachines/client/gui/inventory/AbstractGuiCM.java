package org.dave.CompactMachines.client.gui.inventory;

import java.awt.Color;
import java.util.List;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.dave.CompactMachines.integration.thaumcraft.client.ThaumcraftEssentiaIcon;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import thaumcraft.api.aspects.Aspect;

/**
 * Shared rendering helpers for the machine and interface GUIs.
 */
@SideOnly(Side.CLIENT)
public abstract class AbstractGuiCM extends GuiContainer {

    protected AbstractGuiCM(Container container) {
        super(container);
    }

    protected boolean isPointInRegion(int x, int y, int width, int height, int mouseX, int mouseY) {
        return func_146978_c(x, y, width, height, mouseX, mouseY);
    }

    protected void drawGauge(int xOffset, int yOffset, IIcon icon, ResourceLocation texture, int level,
        boolean halfWidth) {
        int verticalOffset = 0;

        if (texture != null) {
            bindTexture(texture);
        }

        while (level > 0) {
            int textureHeight;
            if (level > 4) {
                textureHeight = 4;
                level -= 4;
            } else {
                textureHeight = level;
                level = 0;
            }

            drawTexturedModelRectFromIcon(
                xOffset,
                yOffset - textureHeight - verticalOffset,
                icon,
                halfWidth ? 2 : 4,
                textureHeight);
            verticalOffset += 4;
        }
    }

    protected void drawEnergyTank(int xOffset, int yOffset, ResourceLocation texture, int u, int v, int level,
        boolean halfWidth) {
        int verticalOffset = 0;

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        bindTexture(texture);

        while (level > 0) {
            int textureHeight;
            if (level > 4) {
                textureHeight = 4;
                level -= 4;
            } else {
                textureHeight = level;
                level = 0;
            }

            drawTexturedModalRect(
                xOffset,
                yOffset - textureHeight - verticalOffset,
                u,
                v,
                halfWidth ? 2 : 4,
                textureHeight);
            verticalOffset += 4;
        }
    }

    protected void drawGasTank(int xOffset, int yOffset, GasStack stack, int level, boolean halfWidth) {
        if (stack == null) {
            return;
        }

        Gas gas = stack.getGas();
        if (gas == null) {
            return;
        }

        IIcon icon = gas.getIcon();
        if (icon == null) {
            icon = Blocks.flowing_lava.getIcon(0, 0);
        }

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        drawGauge(xOffset, yOffset, icon, TextureMap.locationBlocksTexture, level, halfWidth);
    }

    protected void drawFluidTank(int xOffset, int yOffset, FluidStack fluidStack, int level, boolean halfWidth) {
        if (fluidStack == null) {
            return;
        }

        Fluid fluid = fluidStack.getFluid();
        if (fluid == null) {
            return;
        }

        IIcon icon = fluid.getIcon(fluidStack);
        if (icon == null) {
            icon = Blocks.flowing_lava.getIcon(0, 0);
        }

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        bindTexture(fluid);
        drawGauge(xOffset, yOffset, icon, null, level, halfWidth);
    }

    protected void drawFluidTank(int xOffset, int yOffset, Fluid fluid, int amount, int level, boolean halfWidth) {
        if (fluid == null || amount <= 0) {
            return;
        }
        drawFluidTank(xOffset, yOffset, new FluidStack(fluid, amount), level, halfWidth);
    }

    protected void drawEssentiaTank(int xOffset, int yOffset, Aspect aspect, int level, boolean halfWidth) {
        if (aspect == null) {
            return;
        }

        IIcon icon = ThaumcraftEssentiaIcon.get();
        if (icon == null) {
            return;
        }

        Color aspectColor = new Color(aspect.getColor());
        GL11.glColor4f(
            aspectColor.getRed() / 256f,
            aspectColor.getGreen() / 256f,
            aspectColor.getBlue() / 256f,
            aspectColor.getAlpha() / 256f);

        drawGauge(xOffset, yOffset, icon, TextureMap.locationBlocksTexture, level, halfWidth);
    }

    protected void bindTexture(ResourceLocation texture) {
        mc.renderEngine.bindTexture(texture);
    }

    protected void bindTexture(Fluid fluid) {
        if (fluid.getSpriteNumber() == 0) {
            mc.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        } else {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, fluid.getSpriteNumber());
        }
    }

    protected void drawTooltip(List<String> lines, int x, int y) {
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);

        int tooltipWidth = 0;
        for (String line : lines) {
            int width = fontRendererObj.getStringWidth(line);
            if (width > tooltipWidth) {
                tooltipWidth = width;
            }
        }

        int xStart = x - (12 + tooltipWidth);
        int yStart = y - 12;
        int tooltipHeight = 8;

        if (lines.size() > 1) {
            tooltipHeight += 2 + (lines.size() - 1) * 10;
        }

        if (guiTop + yStart + tooltipHeight + 6 > height) {
            yStart = height - tooltipHeight - guiTop - 6;
        }

        zLevel = 300.0F;
        itemRender.zLevel = 300.0F;
        int color1 = -267386864;
        drawGradientRect(xStart - 3, yStart - 4, xStart + tooltipWidth + 3, yStart - 3, color1, color1);
        drawGradientRect(
            xStart - 3,
            yStart + tooltipHeight + 3,
            xStart + tooltipWidth + 3,
            yStart + tooltipHeight + 4,
            color1,
            color1);
        drawGradientRect(xStart - 3, yStart - 3, xStart + tooltipWidth + 3, yStart + tooltipHeight + 3, color1, color1);
        drawGradientRect(xStart - 4, yStart - 3, xStart - 3, yStart + tooltipHeight + 3, color1, color1);
        drawGradientRect(
            xStart + tooltipWidth + 3,
            yStart - 3,
            xStart + tooltipWidth + 4,
            yStart + tooltipHeight + 3,
            color1,
            color1);

        int color2 = 1347420415;
        int color3 = (color2 & 16711422) >> 1 | color2 & -16777216;
        drawGradientRect(xStart - 3, yStart - 3 + 1, xStart - 3 + 1, yStart + tooltipHeight + 3 - 1, color2, color3);
        drawGradientRect(
            xStart + tooltipWidth + 2,
            yStart - 3 + 1,
            xStart + tooltipWidth + 3,
            yStart + tooltipHeight + 3 - 1,
            color2,
            color3);
        drawGradientRect(xStart - 3, yStart - 3, xStart + tooltipWidth + 3, yStart - 3 + 1, color2, color2);
        drawGradientRect(
            xStart - 3,
            yStart + tooltipHeight + 2,
            xStart + tooltipWidth + 3,
            yStart + tooltipHeight + 3,
            color3,
            color3);

        for (int index = 0; index < lines.size(); ++index) {
            String line = lines.get(index);
            line = (index == 0 ? "\u00a7" + Integer.toHexString(15) : "\u00a77") + line;
            fontRendererObj.drawStringWithShadow(line, xStart, yStart, -1);

            if (index == 0) {
                yStart += 2;
            }
            yStart += 10;
        }

        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_DEPTH_TEST);

        zLevel = 0.0F;
        itemRender.zLevel = 0.0F;
    }
}
