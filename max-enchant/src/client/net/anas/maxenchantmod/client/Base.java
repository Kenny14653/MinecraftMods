package net.anas.maxenchantmod.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Page bar, toasts and clickable text shared by the Max Enchant pages. */
public abstract class Base extends Screen {
    public static final String[] PAGES = {"Enchant", "Presets", "Rules"};
    static int lastPage;

    protected record Hot(int x, int y, int w, int h, int button, Runnable action) {
        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    protected final List<Hot> hots = new ArrayList<>();
    private final int page;
    private String toastText;
    private long toastEnd;

    protected Base(String title, int page) {
        super(Component.literal(title));
        this.page = page;
        lastPage = page;
    }

    static Screen page(int i) {
        return switch (i) {
            case 1 -> new PresetsScreen();
            case 2 -> new RulesScreen();
            default -> new EnchantScreen();
        };
    }

    protected void addNav() {
        int bw = 56;
        int x = width - 6 - PAGES.length * (bw + 2) + 2;
        for (int i = 0; i < PAGES.length; i++) {
            final int p = i;
            Button b = addRenderableWidget(Button.builder(Component.literal(PAGES[i]), x2 -> { Store.save(); minecraft.gui.setScreen(page(p)); })
                    .bounds(x + i * (bw + 2), 2, bw, 16).build());
            b.active = i != page;
        }
    }

    protected Button button(String label, int x, int y, int w, String tip, Runnable r) {
        Button.Builder b = Button.builder(Component.literal(label), x2 -> r.run()).bounds(x, y, w, 18);
        if (tip != null) b.tooltip(Tooltip.create(Component.literal(tip)));
        return addRenderableWidget(b.build());
    }

    protected void toast(String s) { toastText = s; toastEnd = System.currentTimeMillis() + 3000; }

    protected void drawToast(GuiGraphicsExtractor g, int cx, int y) {
        if (toastText != null && System.currentTimeMillis() < toastEnd) {
            int w = font.width(toastText);
            g.fill(cx - w / 2 - 4, y - 3, cx + w / 2 + 4, y + 11, 0xD0000000);
            g.centeredText(font, toastText, cx, y, 0xFF80FF80);
        }
    }

    protected void link(GuiGraphicsExtractor g, String s, int x, int y, int color, Runnable r) {
        g.text(font, s, x, y, color, false);
        hots.add(new Hot(x - 1, y - 2, font.width(s) + 2, 12, -1, r));
    }

    protected static String fit(Font font, String s, int w) {
        if (font.width(s) <= w) return s;
        while (s.length() > 1 && font.width(s + "...") > w) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    protected static int parseInt(String s, int def, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(s.trim()))); } catch (Exception e) { return def; }
    }

    protected static String roman(int level) {
        if (level <= 0) return "";
        if (level > 10) return String.valueOf(level);
        return new String[]{"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"}[level - 1];
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        hots.clear();
        super.extractRenderState(g, mx, my, partial);
        g.text(font, title, 6, 6, 0xFFFFFFFF, false);
        if (!Rules.installed()) g.text(font, "This server doesn't have Max Enchant 2.0, so nothing can be changed here.", 6, height - 10, 0xFFFF8080, false);
        else if (!Rules.canUse) g.text(font, "This server doesn't let you use Max Enchant right now (see Rules).", 6, height - 10, 0xFFFF8080, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        for (Hot h : new ArrayList<>(hots)) {
            if (h.hit(event.x(), event.y()) && (h.button() < 0 || h.button() == event.button())) { h.action().run(); return true; }
        }
        return false;
    }

    @Override
    public void onClose() { Store.save(); super.onClose(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
