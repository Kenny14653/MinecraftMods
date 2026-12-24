package dev.effectmenu.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Shared page bar, theme colors, icons, toasts and clickable text for every Effect Menu page. */
public abstract class BaseScreen extends Screen {
    public static final String[] PAGES = {"Effects", "Active", "Presets", "Tools", "Random", "Auto", "Look", "Admin"};
    public static int lastPage = 0;

    protected record Hot(int x, int y, int w, int h, int button, Runnable action) {
        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    protected final List<Hot> hots = new ArrayList<>();
    private String toastText;
    private long toastEnd;
    private final int pageIndex;

    protected BaseScreen(String title, int pageIndex) {
        super(Component.literal(title));
        this.pageIndex = pageIndex;
        if (pageIndex >= 0) lastPage = pageIndex;
    }

    public static Screen page(int i) {
        return switch (i) {
            case 1 -> new ActiveScreen();
            case 2 -> new PresetsScreen(false);
            case 3 -> new ToolsScreen();
            case 4 -> new RandomScreen();
            case 5 -> new AutoScreen();
            case 6 -> new LookScreen();
            case 7 -> new AdminScreen();
            default -> new EffectsScreen();
        };
    }

    protected void addNav() {
        int gap = 2;
        int bw = Math.max(34, Math.min(56, (width - 92) / PAGES.length - gap));
        int x = width - 6 - PAGES.length * (bw + gap) + gap;
        for (int i = 0; i < PAGES.length; i++) {
            final int page = i;
            Button b = addRenderableWidget(Button.builder(Component.literal(PAGES[i]), btn -> {
                Config.save();
                minecraft.gui.setScreen(page(page));
            }).bounds(x + i * (bw + gap), 2, bw, 16).build());
            b.active = i != pageIndex;
        }
    }

    protected Button button(String label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 18).build());
    }

    protected Button button(String label, int x, int y, int w, String tip, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 18)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(tip))).build());
    }

    protected void toast(String s) {
        toastText = s;
        toastEnd = System.currentTimeMillis() + 3000;
    }

    protected void drawToast(GuiGraphicsExtractor g, int cx, int y) {
        if (toastText != null && System.currentTimeMillis() < toastEnd) {
            int w = font.width(toastText);
            g.fill(cx - w / 2 - 4, y - 3, cx + w / 2 + 4, y + 11, 0xD0000000);
            g.centeredText(font, toastText, cx, y, 0xFF80FF80);
        }
    }

    protected void drawTitle(GuiGraphicsExtractor g) { g.text(font, title, 6, 6, 0xFFFFFFFF); }

    protected void panel(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) { g.fill(x1, y1, x2, y2, Theme.panel()); }

    protected static void icon(GuiGraphicsExtractor g, String id, int x, int y, int size) {
        Catalog.Info i = Catalog.byId(id);
        if (i == null) {
            g.fill(x, y, x + size, y + size, 0xFF555555);
            return;
        }
        g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(i.holder()), x, y, size, size);
    }

    protected static String fit(Font font, String s, int w) {
        if (font.width(s) <= w) return s;
        while (s.length() > 1 && font.width(s + "...") > w) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    protected void link(GuiGraphicsExtractor g, String s, int x, int y, int color, Runnable action) {
        g.text(font, s, x, y, color, false);
        hots.add(new Hot(x - 1, y - 2, font.width(s) + 2, 12, -1, action));
    }

    protected static int parseInt(String s, int def, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(s.trim()))); } catch (Exception e) { return def; }
    }

    /** Seconds from text: "inf" or "-1" = infinite. Also accepts 5m / 2h. */
    protected static int parseSeconds(String s, int def) {
        s = s.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("inf") || s.equals("-1") || s.equals("\u221e")) return -1;
        try {
            if (s.endsWith("h")) return Math.max(1, (int) Math.min(Integer.MAX_VALUE / 20, Double.parseDouble(s.substring(0, s.length() - 1)) * 3600));
            if (s.endsWith("m")) return Math.max(1, (int) Math.min(Integer.MAX_VALUE / 20, Double.parseDouble(s.substring(0, s.length() - 1)) * 60));
            if (s.endsWith("s")) s = s.substring(0, s.length() - 1);
            return Math.max(1, (int) Math.min(Integer.MAX_VALUE / 20, Long.parseLong(s)));
        } catch (Exception e) {
            return def;
        }
    }

    /** A scrollable list of every effect with a tick box, for exclusion and hide lists. */
    protected final class TickList {
        final int x, y, w, h;
        final Predicate<String> ticked;
        final Consumer<String> toggle;
        int scroll;
        String filter = "";

        TickList(int x, int y, int w, int h, Predicate<String> ticked, Consumer<String> toggle) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.ticked = ticked; this.toggle = toggle;
        }

        List<Catalog.Info> items() {
            String f = filter.trim().toLowerCase(Locale.ROOT);
            List<Catalog.Info> out = new ArrayList<>();
            for (Catalog.Info i : Catalog.all()) if (f.isEmpty() || i.search().contains(f)) out.add(i);
            return out;
        }

        void draw(GuiGraphicsExtractor g, int mx, int my) {
            panel(g, x - 2, y - 2, x + w + 2, y + h + 2);
            List<Catalog.Info> items = items();
            int rows = h / 12;
            scroll = Math.max(0, Math.min(scroll, Math.max(0, items.size() - rows)));
            for (int k = 0; k < rows && scroll + k < items.size(); k++) {
                Catalog.Info i = items.get(scroll + k);
                int ry = y + k * 12;
                if (mx >= x && mx < x + w && my >= ry && my < ry + 12) g.fill(x, ry, x + w, ry + 12, Theme.hover());
                boolean on = ticked.test(i.id());
                g.fill(x + 2, ry + 2, x + 10, ry + 10, 0xFF000000);
                if (on) g.fill(x + 3, ry + 3, x + 9, ry + 9, 0xFFFF6060);
                icon(g, i.id(), x + 13, ry + 1, 10);
                g.text(font, fit(font, i.name(), w - 30), x + 26, ry + 2, on ? Theme.highlight() : Theme.text(), false);
                final String id = i.id();
                hots.add(new Hot(x, ry, w, 12, 0, () -> toggle.accept(id)));
            }
        }

        boolean scroll(double mx, double my, double sy) {
            if (mx >= x && mx < x + w && my >= y && my < y + h) {
                scroll -= (int) Math.signum(sy) * 3;
                if (scroll < 0) scroll = 0;
                return true;
            }
            return false;
        }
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
            if (h.hit(event.x(), event.y()) && (h.button() < 0 || h.button() == event.button())) {
                h.action().run();
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        Config.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
