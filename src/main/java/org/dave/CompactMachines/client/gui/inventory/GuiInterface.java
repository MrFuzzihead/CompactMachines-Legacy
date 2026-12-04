package org.dave.CompactMachines.client.gui.inventory;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.integration.thaumcraft.ThaumcraftSharedStorage;
import org.dave.CompactMachines.inventory.ContainerInterface;
import org.dave.CompactMachines.network.MessageHoppingModeChange;
import org.dave.CompactMachines.network.PacketHandler;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Textures;
import org.dave.CompactMachines.tileentity.TileEntityInterface;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;

@SideOnly(Side.CLIENT)
public class GuiInterface extends AbstractGuiCM {

    private TileEntityInterface tileEntityInterface;

    private static int tankHeight = 16;

    private GuiButton hoppingButton;

    public GuiInterface(InventoryPlayer inventoryPlayer, TileEntityInterface tileEntityInterface) {
        super(new ContainerInterface(inventoryPlayer, tileEntityInterface));
        this.tileEntityInterface = tileEntityInterface;
        xSize = 176;
        ySize = 187;
    }

    @Override
    public void initGui() {
        super.initGui();
        int buttonWidth = 80;

        int xStart = (width - xSize) / 2;
        int yStart = (height - ySize) / 2;

        hoppingButton = new GuiButton(
            0,
            xStart + (xSize / 2 - buttonWidth / 2),
            yStart + 17,
            buttonWidth,
            20,
            "Import");
        this.buttonList.add(hoppingButton);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int nextHoppingMode = tileEntityInterface._hoppingmode + 1;
        if (nextHoppingMode > 3) {
            nextHoppingMode = 0;
        }

        MessageHoppingModeChange packet = new MessageHoppingModeChange(
            tileEntityInterface.xCoord,
            tileEntityInterface.yCoord,
            tileEntityInterface.zCoord,
            tileEntityInterface.coords,
            tileEntityInterface.side,
            nextHoppingMode);
        PacketHandler.INSTANCE.sendToServer(packet);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {
        String containerName = StatCollector.translateToLocal(tileEntityInterface.getInventoryName());
        fontRendererObj
            .drawString(containerName, xSize / 2 - fontRendererObj.getStringWidth(containerName) / 2, 6, 4210752);
        fontRendererObj
            .drawString(StatCollector.translateToLocal(Names.Containers.VANILLA_INVENTORY), 8, ySize - 96 + 2, 4210752);

        Fluid fluid = FluidRegistry.getFluid(tileEntityInterface._fluidid);
        if (tileEntityInterface._fluidamount > 0 && fluid != null) {
            int tankSize = tileEntityInterface._fluidamount * tankHeight / ConfigurationHandler.capacityFluid;
            drawFluidTank(
                76,
                61,
                fluid,
                tileEntityInterface._fluidamount,
                tankSize,
                tileEntityInterface._gasamount > 0);
        }

        if (tileEntityInterface._gasamount > 0) {
            GasStack gas = new GasStack(tileEntityInterface._gasid, tileEntityInterface._gasamount);
            int tankSize = tileEntityInterface._gasamount * tankHeight / ConfigurationHandler.capacityGas;
            boolean haveFluid = tileEntityInterface._fluidamount > 0;
            drawGasTank(haveFluid ? 78 : 76, 61, gas, tankSize, haveFluid);
        }

        if (tileEntityInterface._energy > 0) {
            int energySize = tileEntityInterface._energy * tankHeight / ConfigurationHandler.capacityRF;
            drawEnergyTank(80, 61, Textures.Gui.INTERFACE, 176, 0, energySize, 16);
        }

        if (tileEntityInterface._aspectamount > 0) {
            int tankSize = tileEntityInterface._aspectamount * tankHeight / ConfigurationHandler.capacityEssentia;
            Aspect aspect = ThaumcraftSharedStorage.getAspectForID(tileEntityInterface._aspectid);
            boolean haveEnergy = tileEntityInterface._energy > 0;
            drawEssentiaTank(haveEnergy ? 98 : 96, 61, aspect, tankSize, haveEnergy);
        }

        String hoppingText = StatCollector.translateToLocal("container.cm:hoppingMode.disabled");
        if (tileEntityInterface._hoppingmode == 1) {
            hoppingText = StatCollector.translateToLocal("container.cm:hoppingMode.importing");
        } else if (tileEntityInterface._hoppingmode == 2) {
            hoppingText = StatCollector.translateToLocal("container.cm:hoppingMode.exporting");
        } else if (tileEntityInterface._hoppingmode == 3) {
            hoppingText = StatCollector.translateToLocal("container.cm:hoppingMode.auto");
        }
        hoppingButton.displayString = hoppingText;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float var1, int var2, int var3) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        this.mc.getTextureManager()
            .bindTexture(Textures.Gui.INTERFACE);

        int xStart = (width - xSize) / 2;
        int yStart = (height - ySize) / 2;
        this.drawTexturedModalRect(xStart, yStart, 0, 0, xSize, ySize);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float gameTicks) {
        super.drawScreen(mouseX, mouseY, gameTicks);

        drawTooltips(mouseX, mouseY);
    }

    public void drawTooltips(int mouseX, int mouseY) {
        List<String> lines = new ArrayList<String>(2);

        if (isPointInRegion(79, 44, 18, 18, mouseX, mouseY)) {
            String side = ForgeDirection.getOrientation(tileEntityInterface.side)
                .toString();
            side = side.substring(0, 1) + side.substring(1)
                .toLowerCase();
            lines.add(side);

            if (tileEntityInterface._energy > 0) {
                lines.add("RF: " + tileEntityInterface._energy);
            }

            Fluid fluid = FluidRegistry.getFluid(tileEntityInterface._fluidid);
            if (tileEntityInterface._fluidamount > 0 && fluid != null) {
                FluidStack fluidStack = new FluidStack(fluid, tileEntityInterface._fluidamount);
                lines.add(fluidStack.getLocalizedName() + ": " + tileEntityInterface._fluidamount);
            }

            if (tileEntityInterface._gasamount > 0) {
                GasStack gasStack = new GasStack(tileEntityInterface._gasid, tileEntityInterface._gasamount);
                Gas gas = gasStack.getGas();
                if (gas != null) {
                    lines.add(gas.getLocalizedName() + ": " + tileEntityInterface._gasamount);
                }
            }

            if (tileEntityInterface._mana > 0) {
                double ratio = (tileEntityInterface._mana * 1.0 / ConfigurationHandler.capacityMana);
                if (ratio > 1) {
                    ratio = 1.0;
                }
                lines.add(
                    String
                        .format("%s: %.1f%%", StatCollector.translateToLocal("tooltip.cm:machine.mana"), ratio * 100));
            }

            if (tileEntityInterface._aspectamount > 0) {
                Aspect aspect = ThaumcraftSharedStorage.getAspectForID(tileEntityInterface._aspectid);
                EntityPlayer player = Minecraft.getMinecraft().thePlayer;
                if (player != null && aspect != null) {
                    if (ThaumcraftApiHelper.hasDiscoveredAspect(player.getCommandSenderName(), aspect)) {
                        lines.add(aspect.getName() + ": " + tileEntityInterface._aspectamount);
                    } else {
                        lines.add(
                            StatCollector.translateToLocal("tooltip.cm:machine.unknownaspect") + ": "
                                + tileEntityInterface._aspectamount);
                    }
                }
            }
        }

        if (lines.size() > 0) {
            drawTooltip(lines, mouseX, mouseY);
        }
    }

}
