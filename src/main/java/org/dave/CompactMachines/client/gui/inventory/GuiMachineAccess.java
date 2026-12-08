package org.dave.CompactMachines.client.gui.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.StatCollector;

import org.dave.CompactMachines.network.MessageMachineAccessAction;
import org.dave.CompactMachines.network.MessageMachineAccessRequest;
import org.dave.CompactMachines.network.MessageMachineAccessResponse;
import org.dave.CompactMachines.network.PacketHandler;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiMachineAccess extends GuiScreen {

    private static final int WIDTH = 220;
    private static final int HEIGHT = 190;

    private final int roomId;
    private String ownerName = "";
    private boolean locked;
    private boolean canManage;
    private String error = "";
    private List<String> allowlist = new ArrayList<String>();

    private int left;
    private int top;
    private GuiTextField nameField;
    private GuiButton lockButton;
    private GuiButton addButton;
    private GuiButton removeButton;

    public GuiMachineAccess(int roomId) {
        this.roomId = roomId;
    }

    @Override
    public void initGui() {
        super.initGui();
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;

        lockButton = new GuiButton(0, left + 10, top + 156, 70, 20, "");
        addButton = new GuiButton(1, left + 145, top + 132, 30, 20, "+");
        removeButton = new GuiButton(2, left + 177, top + 132, 36, 20, "-");
        buttonList.add(lockButton);
        buttonList.add(addButton);
        buttonList.add(removeButton);
        buttonList.add(
            new GuiButton(
                3,
                left + 140,
                top + 156,
                70,
                20,
                StatCollector.translateToLocal("gui.cm:machine.access.done")));

        nameField = new GuiTextField(fontRendererObj, left + 10, top + 132, 130, 20);
        nameField.setMaxStringLength(32);
        nameField.setFocused(false);

        if (roomId >= 0) {
            PacketHandler.INSTANCE.sendToServer(new MessageMachineAccessRequest(roomId));
        } else {
            error = "gui.cm:machine.access.noroom";
        }
    }

    public void apply(MessageMachineAccessResponse response) {
        if (response.getRoomId() != roomId) {
            return;
        }
        ownerName = response.getOwnerName();
        locked = response.isLocked();
        canManage = response.canManage();
        error = response.getError();
        allowlist = new ArrayList<String>(response.getAllowlist());
        Collections.sort(allowlist);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (lockButton != null) {
            lockButton.displayString = StatCollector
                .translateToLocal(locked ? "gui.cm:machine.access.unlock" : "gui.cm:machine.access.lock");
            lockButton.enabled = canManage;
            addButton.enabled = canManage;
            removeButton.enabled = canManage;
            nameField.setEnabled(canManage);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(left - 2, top - 2, left + WIDTH + 2, top + HEIGHT + 2, 0xFF2D2D2D);
        drawRect(left, top, left + WIDTH, top + HEIGHT, 0xFFC6C6C6);

        String title = StatCollector.translateToLocal("gui.cm:machine.access.title") + " #" + roomId;
        drawCenteredString(fontRendererObj, title, width / 2, top + 8, 0x404040);
        fontRendererObj.drawString(
            StatCollector.translateToLocal("gui.cm:machine.access.owner") + " "
                + (ownerName == null || ownerName.isEmpty() ? "-" : ownerName),
            left + 10,
            top + 28,
            0x404040);
        fontRendererObj.drawString(
            StatCollector.translateToLocal(locked ? "gui.cm:machine.access.locked" : "gui.cm:machine.access.open"),
            left + 10,
            top + 42,
            0x404040);
        fontRendererObj.drawString(
            StatCollector.translateToLocal("gui.cm:machine.access.allowlist"),
            left + 10,
            top + 60,
            0x404040);

        int y = top + 74;
        if (allowlist.isEmpty()) {
            fontRendererObj
                .drawString(StatCollector.translateToLocal("gui.cm:machine.access.empty"), left + 14, y, 0x606060);
        } else {
            for (int i = 0; i < allowlist.size() && i < 5; i++) {
                fontRendererObj.drawString(allowlist.get(i), left + 14, y, 0x404040);
                y += 10;
            }
            if (allowlist.size() > 5) {
                fontRendererObj.drawString("... +" + (allowlist.size() - 5), left + 14, y, 0x606060);
            }
        }

        if (error != null && !error.isEmpty()) {
            fontRendererObj.drawString(StatCollector.translateToLocal(error), left + 10, top + 118, 0xAA0000);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
        if (nameField != null) {
            nameField.drawTextBox();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 3) {
            mc.displayGuiScreen(null);
            return;
        }
        if (!canManage) {
            return;
        }

        if (button.id == 0) {
            sendAction(MessageMachineAccessAction.TOGGLE_LOCK, "");
        } else if (button.id == 1 || button.id == 2) {
            String name = nameField.getText()
                .trim();
            if (!name.isEmpty()) {
                sendAction(button.id == 1 ? MessageMachineAccessAction.ADD : MessageMachineAccessAction.REMOVE, name);
            }
        }
    }

    private void sendAction(int action, String name) {
        PacketHandler.INSTANCE.sendToServer(new MessageMachineAccessAction(roomId, action, name));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (nameField != null) {
            nameField.mouseClicked(mouseX, mouseY, mouseButton);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (nameField != null && nameField.textboxKeyTyped(typedChar, keyCode)) {
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
