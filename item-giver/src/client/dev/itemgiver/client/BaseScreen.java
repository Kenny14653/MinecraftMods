package dev.itemgiver.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Shared top navigation bar, toasts and clickable text for all Item Giver pages. */
public abstract class BaseScreen extends Screen {
    public static final String[] PAGES = {"Items", "Kits", "Mobs", "Build", "Random", "Inventory", "Admin"};

    protected record Hot(int x, int y, int w, int h, Runnable action) {
        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    protected final List<Hot> hots = new ArrayList<>();
    private String toastText;
    private long toastEnd;

    protected BaseScreen(String title) { super(Component.literal(title)); }

    public static Screen page(int i) {
        return switch (i) {
            case 1 -> new KitsScreen();
            case 2 -> new MobsScreen();
            case 3 -> new BuildScreen();
            case 4 -> new RandomScreen();
            case 5 -> new InventoryScreen();
            case 6 -> new AdminScreen();
            default -> new ItemGiverScreen();
        };
    }

    /** Adds the page buttons along the top right. */
    protected void addNav(int current) {
        int gap = 2;
        int bw = Math.max(34, Math.min(58, (width - 90) / PAGES.length - gap));
        int x = width - 6 - PAGES.length * (bw + gap) + gap;
        for (int i = 0; i < PAGES.length; i++) {
            final int page = i;
            Button b = addRenderableWidget(Button.builder(Component.literal(PAGES[i]), btn -> {
                ClientConfig.save();
                minecraft.gui.setScreen(page(page));
            }).bounds(x + i * (bw + gap), 2, bw, 16).build());
            b.active = i != current;
        }
    }

    protected void toast(String s) {
        toastText = s;
        toastEnd = System.currentTimeMillis() + 3000;
    }

    protected void drawToast(GuiGraphicsExtractor g, int cx, int y) {
        if (toastText != null && System.currentTimeMillis() < toastEnd) {
            int w = font.width(toastText);
            g.fill(cx - w / 2 - 4, y - 3, cx + w / 2 + 4, y + 11, 0xC0000000);
            g.centeredText(font, toastText, cx, y, 0xFF80FF80);
        }
    }

    protected void drawTitle(GuiGraphicsExtractor g) {
        g.text(font, title, 6, 6, 0xFFFFFFFF);
    }

    protected static String fit(Font font, String s, int w) {
        if (font.width(s) <= w) return s;
        while (s.length() > 1 && font.width(s + "...") > w) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    protected void link(GuiGraphicsExtractor g, String s, int x, int y, int color, Runnable action) {
        g.text(font, s, x, y, color);
        hots.add(new Hot(x, y - 2, font.width(s), 12, action));
    }

    protected static int parseInt(String s, int def, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(s.trim()))); } catch (Exception e) { return def; }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        hots.clear();
        super.extractRenderState(g, mx, my, partial);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        for (Hot h : new ArrayList<>(hots)) {
            if (h.hit(event.x(), event.y())) {
                h.action().run();
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
