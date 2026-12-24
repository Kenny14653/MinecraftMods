package net.anas.maxenchantmod.client;

import net.anas.maxenchantmod.network.SetLevelPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Shift+J: type the level J should give. Enter or Set saves it, Esc cancels. */
public class LevelScreen extends Screen {
    private EditBox box;
    private String error = "";

    public LevelScreen() {
        super(Component.literal("Max Enchant level"));
    }

    @Override
    protected void init() {
        int cx = width / 2, y = height / 2 - 10;
        box = new EditBox(font, cx - 60, y, 120, 20, Component.literal("Level"));
        box.setMaxLength(10);
        box.setValue(String.valueOf(MaxEnchantClient.level));
        addRenderableWidget(box);
        addRenderableWidget(Button.builder(Component.literal("Set"), b -> save()).bounds(cx - 62, y + 28, 60, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose()).bounds(cx + 2, y + 28, 60, 20).build());
        setInitialFocus(box);
    }

    private void save() {
        long v;
        try {
            v = Long.parseLong(box.getValue().trim());
        } catch (NumberFormatException e) {
            error = "Type a whole number.";
            return;
        }
        if (v < 1 || v > Integer.MAX_VALUE) {
            error = "Use a number from 1 to 2147483647.";
            return;
        }
        MaxEnchantClient.level = (int) v;
        if (ClientPlayNetworking.canSend(SetLevelPayload.TYPE)) ClientPlayNetworking.send(new SetLevelPayload((int) v));
        onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 257 || event.key() == 335) { // Enter
            save();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        int cx = width / 2, y = height / 2 - 10;
        g.centeredText(font, "Max Enchant level", cx, y - 36, 0xFFFFFFFF);
        g.centeredText(font, "The level J gives (Enter to set). Above 255 needs Max Level 255 1.0.1.", cx, y - 20, 0xFFAAAAAA);
        if (!error.isEmpty()) g.centeredText(font, error, cx, y + 56, 0xFFFF6060);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
