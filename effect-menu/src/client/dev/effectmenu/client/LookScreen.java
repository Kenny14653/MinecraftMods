package dev.effectmenu.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;

/** The effect HUD and how the menu looks. */
public class LookScreen extends BaseScreen {
    private TickList hidden;
    private int x0, colW;

    public LookScreen() { super("Effect Menu: Look", 6); }

    private void cycle(int x, int y, String label, String tip, Runnable change) {
        button(label, x, y, colW, tip, () -> { change.run(); Config.save(); rebuildWidgets(); });
    }

    private static String onOff(boolean b) { return b ? "On" : "Off"; }

    @Override
    protected void init() {
        addNav();
        Config c = Config.get();
        int listW = Math.min(170, width / 3);
        int w = width - listW - 24;
        x0 = 6;
        colW = (w - 4) / 2;
        int lx = x0, rx = x0 + colW + 4, y = 34;
        cycle(lx, y, "Effect HUD: " + onOff(c.hudEnabled), "Show your effects on screen with names and times", () -> c.hudEnabled = !c.hudEnabled);
        cycle(rx, y, "Layout: " + (c.hudVertical ? "Vertical" : "Horizontal"), "List the effects down or across", () -> c.hudVertical = !c.hudVertical);
        y += 20;
        cycle(lx, y, "Corner: " + EffectHud.CORNERS[Math.floorMod(c.hudCorner, 4)], "Which corner of the screen", () -> c.hudCorner = (c.hudCorner + 1) % 4);
        cycle(rx, y, "Icon size: " + EffectHud.SIZES[Math.floorMod(c.hudIconSize, 3)], "Size of the icons", () -> c.hudIconSize = (c.hudIconSize + 1) % 3);
        y += 20;
        EditBox bx = new EditBox(font, lx + 70, y, 40, 18, Component.literal("X"));
        bx.setValue(String.valueOf(c.hudX));
        bx.setResponder(s -> { c.hudX = parseInt(s, c.hudX, 0, 2000); Config.save(); });
        addRenderableWidget(bx);
        EditBox by = new EditBox(font, lx + 70 + 70, y, 40, 18, Component.literal("Y"));
        by.setValue(String.valueOf(c.hudY));
        by.setResponder(s -> { c.hudY = parseInt(s, c.hudY, 0, 2000); Config.save(); });
        addRenderableWidget(by);
        cycle(rx, y, "Text color: " + EffectHud.COLORS[Math.floorMod(c.hudTextColor, EffectHud.COLORS.length)], "Color of the names and times",
                () -> c.hudTextColor = (c.hudTextColor + 1) % EffectHud.COLORS.length);
        y += 20;
        cycle(lx, y, "Show level: " + onOff(c.hudShowLevel), "Show II, III...", () -> c.hudShowLevel = !c.hudShowLevel);
        cycle(rx, y, "Show time: " + onOff(c.hudShowTime), "Show the time left (\u221e for forever)", () -> c.hudShowTime = !c.hudShowTime);
        y += 20;
        cycle(lx, y, "5-second warnings: " + onOff(c.hudWarnings), "Tell me above the hotbar when an effect is about to run out", () -> c.hudWarnings = !c.hudWarnings);
        y += 34;
        cycle(lx, y, "Theme: " + Theme.NAMES[Math.floorMod(c.theme, 3)], "Menu colors", () -> c.theme = (c.theme + 1) % 3);
        cycle(rx, y, "Accent: " + Theme.ACCENT_NAMES[Math.floorMod(c.accent, Theme.ACCENT_NAMES.length)], "Highlight color", () -> c.accent = (c.accent + 1) % Theme.ACCENT_NAMES.length);
        y += 20;
        cycle(lx, y, "Background: " + Theme.OPACITY_NAMES[Math.floorMod(c.opacity, 4)], "How see-through the panels are", () -> c.opacity = (c.opacity + 1) % 4);
        cycle(rx, y, "Layout: " + (c.compact ? "Compact" : "Normal"), "Smaller rows and icons fit more effects", () -> c.compact = !c.compact);

        int ex = width - listW - 8;
        EditBox f = new EditBox(font, ex, 34, listW, 16, Component.literal("Filter"));
        f.setHint(Component.literal("Filter..."));
        addRenderableWidget(f);
        hidden = new TickList(ex, 54, listW, height - 54 - 8, id -> c.hudHidden.contains(id), id -> {
            if (!c.hudHidden.remove(id)) c.hudHidden.add(id);
            Config.save();
        });
        f.setResponder(s -> hidden.filter = s);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        g.text(font, "Effect HUD", x0, 23, Theme.text(), false);
        g.text(font, "X / Y gap:", x0, 34 + 45, Theme.dim(), false);
        g.text(font, "Menu look", x0, 137, Theme.text(), false);
        int ex = width - Math.min(170, width / 3) - 8;
        g.text(font, "Hide from HUD (" + Config.get().hudHidden.size() + ")", ex, 23, Theme.text(), false);
        hidden.draw(g, mx, my);
        // Live preview with your real effects, or two samples
        int py = 34 + 100 + 52;
        g.text(font, "Preview:", x0, py, Theme.dim(), false);
        List<MobEffectInstance> list = new ArrayList<>(minecraft.player.getActiveEffects());
        if (list.isEmpty()) {
            Catalog.Info a = Catalog.byId("minecraft:speed"), b = Catalog.byId("minecraft:night_vision");
            if (a != null) list.add(new MobEffectInstance(a.holder(), 1500, 1));
            if (b != null) list.add(new MobEffectInstance(b.holder(), -1, 0));
        }
        if (py + 12 < height - 10) {
            g.enableScissor(x0, py + 12, x0 + colW * 2 + 4, height - 4);
            EffectHud.drawAt(g, list.subList(0, Math.min(list.size(), 4)), font, x0 + 2, py + 14);
            g.disableScissor();
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0 && hidden.scroll(mx, my, sy)) return true;
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
