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
import org.dave.CompactMachines.inventory.ContainerMachine;
import org.dave.CompactMachines.network.MessageMachinePreviewRequest;
import org.dave.CompactMachines.network.MessageMachinePreviewResponse;
import org.dave.CompactMachines.network.PacketHandler;
import org.dave.CompactMachines.reference.Names;
import org.dave.CompactMachines.reference.Textures;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;

@SideOnly(Side.CLIENT)
public class GuiMachine extends AbstractGuiCM {

    private TileEntityMachine tileEntityMachine;

    private static int tankHeight = 16;
    private int previewSize;
    private int[] previewCells;
    private GuiButton previewButton;
    private static int[] xPositions = new int[] { 80, 80, 80, 109, 109, 51 };
    private static int[] yPositions = new int[] { 66, 24, 45, 66, 45, 45 };

    public GuiMachine(InventoryPlayer inventoryPlayer, TileEntityMachine tileEntityMachine) {
        super(new ContainerMachine(inventoryPlayer, tileEntityMachine));
        this.tileEntityMachine = tileEntityMachine;
        xSize = 176;
        ySize = 187;
    }

    @Override
    public void initGui() {
        super.initGui();
        int xStart = (width - xSize) / 2;
        int yStart = (height - ySize) / 2;
        buttonList.add(
            new GuiButton(
                0,
                xStart - 60,
                yStart + 4,
                56,
                20,
                StatCollector.translateToLocal("gui.cm:machine.access.button")));
        previewButton = new GuiButton(
            1,
            xStart - 60,
            yStart + 28,
            56,
            20,
            StatCollector.translateToLocal("gui.cm:machine.preview.button"));
        buttonList.add(previewButton);

        if (tileEntityMachine.coords >= 0) {
            PacketHandler.INSTANCE.sendToServer(new MessageMachinePreviewRequest(tileEntityMachine.coords));
        } else {
            previewButton.enabled = false;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            mc.displayGuiScreen(new GuiMachineAccess(tileEntityMachine.coords));
        } else if (button.id == 1 && tileEntityMachine.coords >= 0) {
            if (previewCells != null && previewSize > 0) {
                mc.displayGuiScreen(new GuiMachinePreview(tileEntityMachine, previewSize, previewCells));
            } else {
                previewButton.displayString = StatCollector.translateToLocal("gui.cm:machine.preview.loading");
                PacketHandler.INSTANCE.sendToServer(new MessageMachinePreviewRequest(tileEntityMachine.coords));
            }
        }
    }

    public void applyPreview(MessageMachinePreviewResponse response) {
        if (response.getRoomId() != tileEntityMachine.coords) {
            return;
        }

        previewSize = response.getSize();
        previewCells = response.getCells();
        if (previewButton != null) {
            previewButton.displayString = StatCollector.translateToLocal(
                previewCells != null && previewSize > 0 ? "gui.cm:machine.preview.open"
                    : "gui.cm:machine.preview.button");
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float gameTicks) {
        super.drawScreen(mouseX, mouseY, gameTicks);

        drawTooltips(mouseX, mouseY);
    }

    public void drawTooltips(int mouseX, int mouseY) {
        List<String> lines = new ArrayList<String>(2);

        for (int i = 0; i < tileEntityMachine._fluidid.length; i++) {
            int fluidId = tileEntityMachine._fluidid[i];
            Fluid fluid = FluidRegistry.getFluid(fluidId);
            int fluidAmount = tileEntityMachine._fluidamount[i];
            int gasId = tileEntityMachine._gasid[i];
            int gasAmount = tileEntityMachine._gasamount[i];
            int energyAmount = tileEntityMachine._energy[i];
            int manaAmount = tileEntityMachine._mana;
            int aspectId = tileEntityMachine._aspectid[i];
            int aspectAmount = tileEntityMachine._aspectamount[i];

            if (isPointInRegion(xPositions[i] - 1, yPositions[i] - 1, 18, 18, mouseX, mouseY)) {
                String side = ForgeDirection.getOrientation(i)
                    .toString();
                side = side.substring(0, 1) + side.substring(1)
                    .toLowerCase();
                lines.add(side);

                if (energyAmount > 0) {
                    lines.add("RF: " + energyAmount);
                }

                if (fluidAmount > 0 && fluid != null) {
                    FluidStack fluidStack = new FluidStack(fluid, fluidAmount);
                    lines.add(fluidStack.getLocalizedName() + ": " + fluidAmount + "mB");
                }

                if (gasAmount > 0) {
                    GasStack gasStack = new GasStack(gasId, gasAmount);
                    Gas gas = gasStack.getGas();
                    if (gas != null) {
                        lines.add(gas.getLocalizedName() + ": " + gasAmount);
                    }
                }

                if (manaAmount > 0) {
                    // TODO: Get rid of hardcoded capacities
                    double ratio = (manaAmount * 1.0 / ConfigurationHandler.capacityMana);
                    if (ratio > 1) {
                        ratio = 1.0;
                    }
                    lines.add(
                        String.format(
                            "%s: %.1f%%",
                            StatCollector.translateToLocal("tooltip.cm:machine.mana"),
                            ratio * 100));
                }

                if (aspectAmount > 0) {
                    Aspect aspect = ThaumcraftSharedStorage.getAspectForID(aspectId);
                    EntityPlayer player = Minecraft.getMinecraft().thePlayer;
                    if (player != null && aspect != null) {
                        if (ThaumcraftApiHelper.hasDiscoveredAspect(player.getCommandSenderName(), aspect)) {
                            lines.add(aspect.getName() + ": " + aspectAmount);
                        } else {
                            lines.add(
                                StatCollector.translateToLocal("tooltip.cm:machine.unknownaspect") + ": "
                                    + aspectAmount);
                        }
                    }
                }
            }
        }

        if (lines.size() > 0) {
            drawTooltip(lines, mouseX, mouseY);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {
        String containerName = StatCollector.translateToLocal(tileEntityMachine.getInventoryName());
        fontRendererObj
            .drawString(containerName, xSize / 2 - fontRendererObj.getStringWidth(containerName) / 2, 6, 4210752);
        fontRendererObj
            .drawString(StatCollector.translateToLocal(Names.Containers.VANILLA_INVENTORY), 8, ySize - 96 + 2, 4210752);

        for (int i = 0; i < tileEntityMachine._fluidid.length; i++) {
            int fluidId = tileEntityMachine._fluidid[i];
            int fluidAmount = tileEntityMachine._fluidamount[i];
            int gasAmount = tileEntityMachine._gasamount[i];

            Fluid fluid = FluidRegistry.getFluid(fluidId);
            if (fluid != null && fluidAmount > 0) {
                FluidStack fluidStack = new FluidStack(fluid, fluidAmount);
                int tankSize = fluidAmount * tankHeight / ConfigurationHandler.capacityFluid;

                drawFluidTank(xPositions[i] - 4, yPositions[i] + 16, fluidStack, tankSize, gasAmount > 0);
            }

            int gasId = tileEntityMachine._gasid[i];
            if (gasId != -1 && gasAmount > 0) {
                GasStack gas = new GasStack(gasId, gasAmount);
                int tankSize = gasAmount * tankHeight / ConfigurationHandler.capacityGas;
                int xOffsetDelta = fluidAmount > 0 ? 2 : 4;

                drawGasTank(xPositions[i] - xOffsetDelta, yPositions[i] + 16, gas, tankSize, fluidAmount > 0);
            }

            int energyAmount = tileEntityMachine._energy[i];
            int aspectAmount = tileEntityMachine._aspectamount[i];
            if (energyAmount > 0) {
                int energySize = energyAmount * tankHeight / ConfigurationHandler.capacityRF;
                drawEnergyTank(xPositions[i], yPositions[i] + 16, Textures.Gui.POWERBAR, 0, 0, energySize, 16);
            }

            if (aspectAmount > 0) {
                int tankSize = aspectAmount * tankHeight / ConfigurationHandler.capacityEssentia;
                Aspect aspect = ThaumcraftSharedStorage.getAspectForID(tileEntityMachine._aspectid[i]);
                int xOffsetDelta = energyAmount > 0 ? 2 : 0;
                drawEssentiaTank(
                    xPositions[i] + 16 + xOffsetDelta,
                    yPositions[i] + 16,
                    aspect,
                    tankSize,
                    energyAmount > 0);
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float var1, int var2, int var3) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        this.mc.getTextureManager()
            .bindTexture(Textures.Gui.MACHINE);

        int xStart = (width - xSize) / 2;
        int yStart = (height - ySize) / 2;
        this.drawTexturedModalRect(xStart, yStart, 0, 0, xSize, ySize);
    }

}
