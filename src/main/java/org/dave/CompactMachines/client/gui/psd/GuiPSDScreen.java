package org.dave.CompactMachines.client.gui.psd;

import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiPSDScreen extends GuiScreen {

    private static final int WIDTH = 256;
    private static final int HEIGHT = 200;

    private static final Page[] PAGES = { new Page("guide.cm:page.intro", "guide.cm:intro"),
        new Page("tile.compactmachines:machine.name.2", "nei.compactmachines.machine.2"),
        new Page("tile.compactmachines:interface.name", "nei.compactmachines.interface"),
        new Page("item.compactmachines:psd.name", "nei.compactmachines.psd"),
        new Page("item.compactmachines:quantumentangler.name", "nei.compactmachines.entangler"),
        new Page("tile.compactmachines:resizingcube.name", "nei.compactmachines.resizingcube") };

    private int page;
    private int left;
    private int top;
    private GuiButton previousButton;
    private GuiButton nextButton;

    public GuiPSDScreen() {
        this(0);
    }

    public GuiPSDScreen(int page) {
        this.page = Math.max(0, Math.min(PAGES.length - 1, page));
    }

    @Override
    public void initGui() {
        super.initGui();
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;

        previousButton = new GuiButton(0, left + 10, top + HEIGHT - 28, 70, 20, "< Prev");
        nextButton = new GuiButton(1, left + WIDTH - 80, top + HEIGHT - 28, 70, 20, "Next >");
        buttonList.add(previousButton);
        buttonList.add(nextButton);
        buttonList.add(
            new GuiButton(
                2,
                left + WIDTH / 2 - 35,
                top + HEIGHT - 28,
                70,
                20,
                StatCollector.translateToLocal("gui.cm:psd.close")));
        updateButtons();
    }

    private void updateButtons() {
        previousButton.enabled = page > 0;
        nextButton.enabled = page < PAGES.length - 1;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0 && page > 0) {
            page--;
        } else if (button.id == 1 && page < PAGES.length - 1) {
            page++;
        } else if (button.id == 2) {
            mc.displayGuiScreen(null);
            return;
        }
        updateButtons();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(left - 2, top - 2, left + WIDTH + 2, top + HEIGHT + 2, 0xFF2D2D2D);
        drawRect(left, top, left + WIDTH, top + HEIGHT, 0xFFC6C6C6);

        Page current = PAGES[page];
        drawCenteredString(
            fontRendererObj,
            StatCollector.translateToLocal(current.titleKey),
            width / 2,
            top + 10,
            0x404040);

        String text = StatCollector.translateToLocal(current.textKey)
            .replace("\\n", "\n");
        List<String> lines = fontRendererObj.listFormattedStringToWidth(text, WIDTH - 24);
        int y = top + 30;
        for (String line : lines) {
            fontRendererObj.drawString(line, left + 12, y, 0x404040);
            y += 10;
        }

        drawCenteredString(fontRendererObj, (page + 1) + " / " + PAGES.length, width / 2, top + HEIGHT - 40, 0x606060);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 203 && page > 0) {
            page--;
            updateButtons();
            return;
        }
        if (keyCode == 205 && page < PAGES.length - 1) {
            page++;
            updateButtons();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static class Page {

        private final String titleKey;
        private final String textKey;

        private Page(String titleKey, String textKey) {
            this.titleKey = titleKey;
            this.textKey = textKey;
        }
    }
}
