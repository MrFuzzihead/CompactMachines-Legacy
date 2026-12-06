package org.dave.CompactMachines.client.gui.inventory;

import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import org.dave.CompactMachines.network.MessageMachinePreviewRequest;
import org.dave.CompactMachines.network.MessageMachinePreviewResponse;
import org.dave.CompactMachines.network.PacketHandler;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiMachinePreview extends GuiScreen {

    private final TileEntityMachine machine;
    private int size;
    private int[] cells;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int tileSize = 12;
    private GuiButton refreshButton;
    private int ticksSinceRefresh;
    private boolean waitingForPreview;

    public GuiMachinePreview(TileEntityMachine machine, int size, int[] cells) {
        this.machine = machine;
        this.size = size;
        this.cells = cells;
    }

    @Override
    public void initGui() {
        super.initGui();
        int mapSize = Math.max(0, size * tileSize);
        panelWidth = Math.max(180, mapSize + 16);
        panelHeight = Math.max(80, mapSize + 50);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        refreshButton = new GuiButton(
            0,
            left + 8,
            top + panelHeight - 28,
            70,
            20,
            StatCollector.translateToLocal("gui.cm:machine.preview.refresh"));
        buttonList.add(refreshButton);
        buttonList.add(
            new GuiButton(
                1,
                left + panelWidth - 78,
                top + panelHeight - 28,
                70,
                20,
                StatCollector.translateToLocal("gui.cm:machine.preview.done")));
        ticksSinceRefresh = 0;
    }

    public void applyPreview(MessageMachinePreviewResponse response) {
        if (response.getRoomId() != machine.coords) {
            return;
        }

        size = response.getSize();
        cells = response.getCells();
        waitingForPreview = false;
        if (refreshButton != null) {
            refreshButton.displayString = StatCollector.translateToLocal("gui.cm:machine.preview.refresh");
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            requestRefresh();
        } else if (button.id == 1) {
            closeToMachine();
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        ticksSinceRefresh++;
        if (ticksSinceRefresh >= 20 && !waitingForPreview) {
            requestRefresh();
        }
    }

    private void requestRefresh() {
        ticksSinceRefresh = 0;
        waitingForPreview = true;
        if (refreshButton != null) {
            refreshButton.displayString = StatCollector.translateToLocal("gui.cm:machine.preview.loading");
        }
        PacketHandler.INSTANCE.sendToServer(new MessageMachinePreviewRequest(machine.coords));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(left - 2, top - 2, left + panelWidth + 2, top + panelHeight + 2, 0xFF2D2D2D);
        drawRect(left, top, left + panelWidth, top + panelHeight, 0xFFC6C6C6);
        drawCenteredString(
            fontRendererObj,
            StatCollector.translateToLocal("gui.cm:machine.preview.title"),
            width / 2,
            top + 6,
            0x404040);

        if (size <= 0 || cells == null) {
            drawCenteredString(
                fontRendererObj,
                StatCollector.translateToLocal("gui.cm:machine.preview.none"),
                width / 2,
                top + 30,
                0x606060);
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }

        int mapLeft = left + (panelWidth - size * tileSize) / 2;
        int mapTop = top + 20;
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                int cellX = mapLeft + x * tileSize;
                int cellY = mapTop + z * tileSize;
                drawRect(cellX, cellY, cellX + tileSize, cellY + tileSize, (x + z) % 2 == 0 ? 0xFF9A9A9A : 0xFF8C8C8C);

                int index = (z * size + x) * 3;
                if (cells == null || index + 2 >= cells.length || cells[index + 2] < 0) {
                    continue;
                }

                Block block = Block.getBlockById(cells[index]);
                if (block == null || block == net.minecraft.init.Blocks.air) {
                    continue;
                }

                int metadata = cells[index + 1];
                IIcon icon = block.getIcon(1, metadata);
                if (icon == null) {
                    icon = block.getIcon(0, metadata);
                }
                float brightness = 0.65F + 0.35F * Math.min(1.0F, cells[index + 2] / (float) Math.max(1, size - 1));
                GL11.glColor4f(brightness, brightness, brightness, 1.0F);
                if (icon != null) {
                    mc.getTextureManager()
                        .bindTexture(TextureMap.locationBlocksTexture);
                    drawTexturedModelRectFromIcon(cellX, cellY, icon, tileSize, tileSize);
                } else {
                    drawRect(
                        cellX,
                        cellY,
                        cellX + tileSize,
                        cellY + tileSize,
                        0xFF000000 | block.getMaterial()
                            .getMaterialMapColor().colorValue);
                }
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) {
            closeToMachine();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    private void closeToMachine() {
        mc.displayGuiScreen(new GuiMachine(mc.thePlayer.inventory, machine));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
