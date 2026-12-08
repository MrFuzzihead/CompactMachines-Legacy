package org.dave.CompactMachines.client.gui.inventory;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.StatCollector;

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

@SideOnly(Side.CLIENT)
public class GuiMachine extends AbstractGuiCM {

    private final TileEntityMachine tileEntityMachine;
    private MessageMachinePreviewResponse previewResponse;
    private GuiButton previewButton;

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
            if (previewResponse != null && previewResponse.getSize() > 0) {
                mc.displayGuiScreen(new GuiMachinePreview(tileEntityMachine, previewResponse));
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

        previewResponse = response;
        if (previewButton != null) {
            previewButton.displayString = StatCollector.translateToLocal(
                previewResponse.getSize() > 0 ? "gui.cm:machine.preview.open" : "gui.cm:machine.preview.button");
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {
        String containerName = StatCollector.translateToLocal(tileEntityMachine.getInventoryName());
        fontRendererObj
            .drawString(containerName, xSize / 2 - fontRendererObj.getStringWidth(containerName) / 2, 6, 4210752);
        fontRendererObj
            .drawString(StatCollector.translateToLocal(Names.Containers.VANILLA_INVENTORY), 8, ySize - 96 + 2, 4210752);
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
