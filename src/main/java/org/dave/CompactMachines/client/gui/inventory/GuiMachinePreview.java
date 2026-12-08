package org.dave.CompactMachines.client.gui.inventory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.network.MessageMachinePreviewRequest;
import org.dave.CompactMachines.network.MessageMachinePreviewResponse;
import org.dave.CompactMachines.network.PacketHandler;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiMachinePreview extends GuiScreen {

    private final TileEntityMachine machine;
    private int size;
    private int[] cells;
    private int[] tilePositions = new int[0];
    private String[] tileTypes = new String[0];
    private int[] entityPositions = new int[0];
    private String[] entityTypes = new String[0];
    private int[] topHeights;
    private int layer;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int tileSize = 12;
    private int mapLeft;
    private int mapTop;
    private boolean isometric;
    private boolean xray;
    private GuiButton refreshButton;
    private GuiButton viewButton;
    private GuiButton xrayButton;
    private int ticksSinceRefresh;
    private boolean waitingForPreview;

    public GuiMachinePreview(TileEntityMachine machine, MessageMachinePreviewResponse response) {
        this.machine = machine;
        this.size = response.getSize();
        this.cells = response.getCells();
        this.tilePositions = response.getTilePositions();
        this.tileTypes = response.getTileTypes();
        this.entityPositions = response.getEntityPositions();
        this.entityTypes = response.getEntityTypes();
        rebuildLayers();
    }

    @Override
    public void initGui() {
        super.initGui();
        int mapSize = Math.max(0, size * tileSize);
        panelWidth = Math.max(180, mapSize + 16);
        panelHeight = Math.max(128, mapSize + 88);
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
        viewButton = new GuiButton(2, left + 8, top + panelHeight - 52, 70, 20, "Iso View");
        buttonList.add(viewButton);
        xrayButton = new GuiButton(3, left + panelWidth - 78, top + panelHeight - 52, 70, 20, "X-Ray Off");
        xrayButton.enabled = isometric;
        buttonList.add(xrayButton);
        ticksSinceRefresh = 0;
    }

    public void applyPreview(MessageMachinePreviewResponse response) {
        if (response.getRoomId() != machine.coords) {
            return;
        }

        int previousSize = size;
        size = response.getSize();
        cells = response.getCells();
        tilePositions = response.getTilePositions();
        tileTypes = response.getTileTypes();
        entityPositions = response.getEntityPositions();
        entityTypes = response.getEntityTypes();
        if (previousSize != size) {
            layer = 0;
        }
        rebuildLayers();
        waitingForPreview = false;
        if (refreshButton != null) {
            refreshButton.displayString = StatCollector.translateToLocal("gui.cm:machine.preview.refresh");
        }
    }

    private void rebuildLayers() {
        topHeights = new int[Math.max(0, size * size)];
        Arrays.fill(topHeights, -1);
        int highest = 0;
        if (size > 0 && cells != null) {
            for (int y = size - 1; y >= 0; y--) {
                for (int z = 0; z < size; z++) {
                    for (int x = 0; x < size; x++) {
                        int index = (y * size + z) * size + x;
                        if (index < cells.length && cells[index] >= 0 && topHeights[z * size + x] < 0) {
                            topHeights[z * size + x] = y;
                            highest = Math.max(highest, y);
                        }
                    }
                }
            }
        }
        if (layer < 0 || layer >= Math.max(1, size)) {
            layer = highest;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            requestRefresh();
        } else if (button.id == 1) {
            closeToMachine();
        } else if (button.id == 2) {
            isometric = !isometric;
            viewButton.displayString = isometric ? "Top View" : "Iso View";
            xrayButton.enabled = isometric;
            if (isometric) {
                xray = true;
                xrayButton.displayString = "X-Ray On";
            }
        } else if (button.id == 3) {
            xray = !xray;
            xrayButton.displayString = xray ? "X-Ray On" : "X-Ray Off";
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
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && size > 0) {
            layer = Math.max(0, Math.min(size - 1, layer + (wheel > 0 ? 1 : -1)));
        }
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
                top + 34,
                0x606060);
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }

        drawCenteredString(
            fontRendererObj,
            isometric ? (xray ? "Isometric X-Ray" : "Isometric surface")
                : "Layer " + layer + " / " + (size - 1) + "  (scroll)",
            width / 2,
            top + 18,
            0x606060);

        mapLeft = left + (panelWidth - size * tileSize) / 2;
        mapTop = top + 30;
        if (isometric) {
            drawIsometric();
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                int cellX = mapLeft + x * tileSize;
                int cellY = mapTop + z * tileSize;
                drawRect(cellX, cellY, cellX + tileSize, cellY + tileSize, (x + z) % 2 == 0 ? 0xFF9A9A9A : 0xFF8C8C8C);

                int index = (layer * size + z) * size + x;
                if (index >= cells.length || cells[index] < 0) {
                    continue;
                }

                int packed = cells[index];
                Block block = Block.getBlockById(packed & 0xFFFF);
                if (block == null || block == net.minecraft.init.Blocks.air) {
                    continue;
                }

                int metadata = (packed >> 16) & 0xFF;
                IIcon icon = block.getIcon(1, metadata);
                if (icon == null) {
                    icon = block.getIcon(0, metadata);
                }
                int height = topHeights[z * size + x];
                float brightness = 0.65F + 0.35F * Math.min(1.0F, Math.max(0, height) / (float) Math.max(1, size - 1));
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
                drawMarkers(x, z, cellX, cellY);
            }
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
        drawBlockTooltip(mouseX, mouseY);
    }

    private void drawIsometric() {
        int baseWidth = 8;
        int baseHeight = 4;
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        boolean found = false;

        if (xray) {
            for (int y = 0; y < size; y++) {
                for (int z = 0; z < size; z++) {
                    for (int x = 0; x < size; x++) {
                        int index = (y * size + z) * size + x;
                        if (index < 0 || index >= cells.length || cells[index] < 0) {
                            continue;
                        }
                        Block block = Block.getBlockById(cells[index] & 0xFFFF);
                        if (isRoomShell(block)) {
                            continue;
                        }
                        double sx = (x - z) * baseWidth / 2.0D;
                        double sy = (x + z) * baseHeight - y * baseHeight;
                        minX = Math.min(minX, sx - baseWidth / 2.0D);
                        maxX = Math.max(maxX, sx + baseWidth / 2.0D);
                        minY = Math.min(minY, sy);
                        maxY = Math.max(maxY, sy + baseHeight * 2.0D + baseHeight * 2.0D);
                        found = true;
                    }
                }
            }
        } else {
            for (int z = 0; z < size; z++) {
                for (int x = 0; x < size; x++) {
                    int height = topHeights[z * size + x];
                    if (height < 0) {
                        continue;
                    }
                    double sx = (x - z) * baseWidth / 2.0D;
                    double sy = (x + z) * baseHeight - height * baseHeight;
                    minX = Math.min(minX, sx - baseWidth / 2.0D);
                    maxX = Math.max(maxX, sx + baseWidth / 2.0D);
                    minY = Math.min(minY, sy);
                    maxY = Math.max(maxY, sy + baseHeight * 2.0D + baseHeight * 2.0D);
                    found = true;
                }
            }
        }

        if (!found) {
            return;
        }

        double contentLeft = left + 8;
        double contentTop = mapTop + 4;
        double contentWidth = panelWidth - 16;
        double contentHeight = panelHeight - 90;
        double spanX = Math.max(1.0D, maxX - minX);
        double spanY = Math.max(1.0D, maxY - minY);
        double scale = Math.min(contentWidth / spanX, contentHeight / spanY);
        scale = Math.max(0.5D, Math.min(6.0D, scale));
        double centerX = (minX + maxX) / 2.0D;
        double centerY = (minY + maxY) / 2.0D;

        boolean cullEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean lightingEnabled = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        if (cullEnabled) {
            GL11.glDisable(GL11.GL_CULL_FACE);
        }
        if (lightingEnabled) {
            GL11.glDisable(GL11.GL_LIGHTING);
        }
        if (depthEnabled) {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
        }
        if (!blendEnabled) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
        mc.getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);

        GL11.glPushMatrix();
        GL11.glTranslatef(
            (float) (contentLeft + contentWidth / 2.0D),
            (float) (contentTop + contentHeight / 2.0D),
            0.0F);
        GL11.glScalef((float) scale, (float) scale, 1.0F);
        GL11.glTranslatef((float) -centerX, (float) -centerY, 0.0F);

        Tessellator tessellator = Tessellator.instance;
        if (xray) {
            for (int y = 0; y < size; y++) {
                for (int z = size - 1; z >= 0; z--) {
                    for (int x = 0; x < size; x++) {
                        int index = (y * size + z) * size + x;
                        if (index < 0 || index >= cells.length || cells[index] < 0) {
                            continue;
                        }
                        int packed = cells[index];
                        Block block = Block.getBlockById(packed & 0xFFFF);
                        if (isRoomShell(block)) {
                            continue;
                        }
                        drawIsoBlock(
                            tessellator,
                            block,
                            (packed >> 16) & 0xFF,
                            y,
                            x,
                            z,
                            0,
                            0,
                            baseWidth,
                            baseHeight,
                            0.62F);
                    }
                }
            }
        } else {
            for (int z = size - 1; z >= 0; z--) {
                for (int x = 0; x < size; x++) {
                    int height = topHeights[z * size + x];
                    if (height < 0) {
                        continue;
                    }
                    int index = (height * size + z) * size + x;
                    if (index < 0 || index >= cells.length || cells[index] < 0) {
                        continue;
                    }
                    int packed = cells[index];
                    drawIsoBlock(
                        tessellator,
                        Block.getBlockById(packed & 0xFFFF),
                        (packed >> 16) & 0xFF,
                        height,
                        x,
                        z,
                        0,
                        0,
                        baseWidth,
                        baseHeight,
                        1.0F);
                }
            }
        }

        GL11.glPopMatrix();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        if (!blendEnabled) {
            GL11.glDisable(GL11.GL_BLEND);
        }
        if (depthEnabled) {
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
        if (lightingEnabled) {
            GL11.glEnable(GL11.GL_LIGHTING);
        }
        if (cullEnabled) {
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
    }

    private boolean isRoomShell(Block block) {
        return block == ModBlocks.innerwall || block == ModBlocks.innerwalldecor
            || block == ModBlocks.innerwallcreative;
    }

    private void drawIsoBlock(Tessellator tessellator, Block block, int metadata, int height, int x, int z, int isoLeft,
        int isoTop, int isoWidth, int isoHeight, float alpha) {
        if (block == null || block == net.minecraft.init.Blocks.air) {
            return;
        }

        IIcon topIcon = block.getIcon(1, metadata);
        if (topIcon == null) {
            topIcon = block.getIcon(0, metadata);
        }
        if (topIcon == null) {
            return;
        }

        int sx = isoLeft + (x - z) * isoWidth / 2;
        int sy = isoTop + (x + z) * isoHeight - height * isoHeight;
        int halfWidth = isoWidth / 2;
        int depth = isoHeight * 2;
        float brightness = 0.65F + 0.35F * Math.min(1.0F, height / (float) Math.max(1, size - 1));

        IIcon leftIcon = block.getIcon(2, metadata);
        IIcon rightIcon = block.getIcon(5, metadata);
        if (leftIcon == null) {
            leftIcon = topIcon;
        }
        if (rightIcon == null) {
            rightIcon = topIcon;
        }

        // Left side
        GL11.glColor4f(brightness * 0.62F, brightness * 0.62F, brightness * 0.62F, alpha);
        drawIsoQuad(
            tessellator,
            leftIcon,
            sx - halfWidth,
            sy + isoHeight,
            sx,
            sy + isoHeight * 2,
            sx,
            sy + isoHeight * 2 + depth,
            sx - halfWidth,
            sy + isoHeight + depth);

        // Right side
        GL11.glColor4f(brightness * 0.78F, brightness * 0.78F, brightness * 0.78F, alpha);
        drawIsoQuad(
            tessellator,
            rightIcon,
            sx,
            sy + isoHeight * 2,
            sx + halfWidth,
            sy + isoHeight,
            sx + halfWidth,
            sy + isoHeight + depth,
            sx,
            sy + isoHeight * 2 + depth);

        // Top face
        GL11.glColor4f(brightness, brightness, brightness, alpha);
        drawIsoQuad(
            tessellator,
            topIcon,
            sx,
            sy,
            sx + halfWidth,
            sy + isoHeight,
            sx,
            sy + isoHeight * 2,
            sx - halfWidth,
            sy + isoHeight);
    }

    private void drawIsoQuad(Tessellator tessellator, IIcon icon, int x1, int y1, int x2, int y2, int x3, int y3,
        int x4, int y4) {
        tessellator.startDrawingQuads();
        tessellator.setNormal(0.0F, 1.0F, 0.0F);
        tessellator.addVertexWithUV(x1, y1, zLevel, icon.getMinU(), icon.getMinV());
        tessellator.addVertexWithUV(x2, y2, zLevel, icon.getMaxU(), icon.getMinV());
        tessellator.addVertexWithUV(x3, y3, zLevel, icon.getMaxU(), icon.getMaxV());
        tessellator.addVertexWithUV(x4, y4, zLevel, icon.getMinU(), icon.getMaxV());
        tessellator.draw();
    }

    private void drawMarkers(int x, int z, int cellX, int cellY) {
        for (int i = 0; i + 2 < tilePositions.length; i += 3) {
            if (tilePositions[i] == x && tilePositions[i + 1] == layer && tilePositions[i + 2] == z) {
                drawRect(cellX + 3, cellY + 3, cellX + 7, cellY + 7, 0xFFFFD24A);
            }
        }
        for (int i = 0; i + 2 < entityPositions.length; i += 3) {
            if (entityPositions[i] == x && entityPositions[i + 1] == layer && entityPositions[i + 2] == z) {
                drawRect(cellX + 8, cellY + 8, cellX + 11, cellY + 11, 0xFF5AB0FF);
            }
        }
    }

    private void drawBlockTooltip(int mouseX, int mouseY) {
        if (isometric || size <= 0 || cells == null || mouseX < mapLeft || mouseY < mapTop) {
            return;
        }

        int x = (mouseX - mapLeft) / tileSize;
        int z = (mouseY - mapTop) / tileSize;
        if (x < 0 || z < 0 || x >= size || z >= size) {
            return;
        }

        int cellX = mapLeft + x * tileSize;
        int cellY = mapTop + z * tileSize;
        drawRect(cellX, cellY, cellX + tileSize, cellY + 1, 0xFFFFFFFF);
        drawRect(cellX, cellY + tileSize - 1, cellX + tileSize, cellY + tileSize, 0xFFFFFFFF);
        drawRect(cellX, cellY, cellX + 1, cellY + tileSize, 0xFFFFFFFF);
        drawRect(cellX + tileSize - 1, cellY, cellX + tileSize, cellY + tileSize, 0xFFFFFFFF);

        List<String> lines = new ArrayList<String>();
        int index = (layer * size + z) * size + x;
        if (index < cells.length && cells[index] >= 0) {
            int packed = cells[index];
            Block block = Block.getBlockById(packed & 0xFFFF);
            int metadata = (packed >> 16) & 0xFF;
            if (block != null && block != net.minecraft.init.Blocks.air) {
                Item item = Item.getItemFromBlock(block);
                lines.add(item == null ? block.getLocalizedName() : new ItemStack(item, 1, metadata).getDisplayName());
            }
        } else {
            lines.add(StatCollector.translateToLocal("gui.cm:machine.preview.empty"));
        }
        for (int i = 0; i < tileTypes.length && i * 3 + 2 < tilePositions.length; i++) {
            if (tilePositions[i * 3] == x && tilePositions[i * 3 + 1] == layer && tilePositions[i * 3 + 2] == z) {
                lines.add("Tile: " + tileTypes[i]);
            }
        }
        for (int i = 0; i < entityTypes.length && i * 3 + 2 < entityPositions.length; i++) {
            if (entityPositions[i * 3] == x && entityPositions[i * 3 + 1] == layer && entityPositions[i * 3 + 2] == z) {
                lines.add("Entity: " + entityTypes[i]);
            }
        }
        lines.add(StatCollector.translateToLocal("gui.cm:machine.preview.layer") + " " + layer);
        drawHoveringText(lines, mouseX, mouseY, fontRendererObj);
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
