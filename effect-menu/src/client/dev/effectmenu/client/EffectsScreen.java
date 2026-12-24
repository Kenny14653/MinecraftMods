package dev.effectmenu.client;

import dev.effectmenu.RemovePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The main page: categories, search, the effect list, multi-select, and settings for the picked effect. */
public class EffectsScreen extends BaseScreen {
    private static final String[] SORTS = {"A to Z", "Z to A", "Good first", "Bad first", "Color"};
    private static final String[][] DURATIONS = {{"10s", "10"}, {"30s", "30"}, {"1m", "60"}, {"5m", "300"}, {"10m", "600"}, {"1h", "3600"}, {"\u221e", "-1"}};

    /** Picked effects (for Apply selected), each with its own settings. Kept while the game runs. */
    public static final LinkedHashMap<String, Spec> selection = new LinkedHashMap<>();
    private static String focus;
    private static int scroll, sideScroll;

    private record Cat(String key, String label) {}

    private final List<Cat> cats = new ArrayList<>();
    private final List<Catalog.Info> shown = new ArrayList<>();
    private EditBox search, durationBox, levelBox;
    private Button applySelButton;
    private String suggestion;
    private int sideX = 6, sideW = 96, listX, listW, listY = 64, listH, px, pw, cols;

    public EffectsScreen() { super("Effect Menu", 0); }

    private Spec cur() {
        if (focus != null && selection.containsKey(focus)) return selection.get(focus);
        return Config.get().defaults;
    }

    private Spec specFor(String id) {
        Spec s = selection.get(id);
        return s != null ? s.copy() : Config.get().defaults.withId(id);
    }

    @Override
    protected void init() {
        Config c = Config.get();
        addNav();
        cats.clear();
        cats.add(new Cat("all", "All effects"));
        cats.add(new Cat("favorites", "Favorites"));
        cats.add(new Cat("recent", "Recently used"));
        cats.add(new Cat("active", "Active now"));
        Catalog.CATEGORIES.forEach((k, v) -> cats.add(new Cat(k, v)));

        pw = Math.max(150, Math.min(190, (int) (width * 0.36)));
        px = width - pw - 6;
        listX = sideX + sideW + 6;
        listW = px - listX - 8;
        listH = height - listY - 28;
        cols = Math.max(1, Math.min(c.columns, Math.max(1, listW / 90)));

        search = new EditBox(font, listX, 22, listW, 18, Component.literal("Search"));
        search.setHint(Component.literal("Search name, ID, what it does (@mod)").withStyle(ChatFormatting.DARK_GRAY));
        search.setMaxLength(80);
        search.setValue(c.lastSearch);
        search.setResponder(s -> { Config.get().lastSearch = s; scroll = 0; refilter(); });
        addRenderableWidget(search);

        int q = (listW - 9) / 4;
        button("Sort: " + SORTS[Math.floorMod(c.sort, SORTS.length)], listX, 42, q + 14, "Change the order", () -> {
            c.sort = (c.sort + 1) % SORTS.length; Config.save(); rebuildWidgets();
        });
        button("Cols: " + c.columns, listX + q + 17, 42, q - 14, "How many columns the list uses", () -> {
            c.columns = c.columns % 3 + 1; Config.save(); rebuildWidgets();
        });
        button("Pick all", listX + 2 * q + 6, 42, q, "Tick every effect shown", () -> {
            for (Catalog.Info i : shown) selection.putIfAbsent(i.id(), c.defaults.withId(i.id()));
        });
        button("Untick", listX + 3 * q + 9, 42, listW - 3 * q - 9, "Untick everything", selection::clear);

        int third = (listW - 6) / 3;
        int by = height - 22;
        applySelButton = button("Apply ticked", listX, by, third, () -> {
            if (selection.isEmpty()) { toast("Tick some effects first"); return; }
            Net.apply(new ArrayList<>(selection.values()), "Applied ticked");
        });
        button("Remove ticked", listX + third + 3, by, third, () -> {
            if (selection.isEmpty()) { toast("Tick some effects first"); return; }
            Net.remove(RemovePayload.LISTED, new ArrayList<>(selection.keySet()), "Removed ticked");
        });
        button("Save preset", listX + 2 * (third + 3), by, listW - 2 * (third + 3), "Save the ticked effects as a preset", () -> {
            if (selection.isEmpty()) { toast("Tick some effects first"); return; }
            Preset p = new Preset();
            p.name = "My Preset " + (c.presets.size() + 1);
            for (Spec s : selection.values()) p.effects.add(s.copy());
            p.icon = p.effects.get(0).id;
            c.presets.add(p);
            Config.save();
            toast("Saved as \"" + p.name + "\" on the Presets page");
        });

        // Settings panel
        int y = 116;
        Spec s = cur();
        durationBox = new EditBox(font, px + 54, y, 56, 18, Component.literal("Seconds"));
        durationBox.setMaxLength(8);
        durationBox.setValue(s.seconds < 0 ? "inf" : String.valueOf(s.seconds));
        durationBox.setTooltip(Tooltip.create(Component.literal("Seconds, or 5m, 2h, or inf for forever")));
        durationBox.setResponder(t -> cur().seconds = parseSeconds(t, cur().seconds));
        addRenderableWidget(durationBox);
        y += 20;
        int dw = (pw - 6) / DURATIONS.length;
        for (int k = 0; k < DURATIONS.length; k++) {
            String[] d = DURATIONS[k];
            button(d[0], px + 3 + k * dw, y, dw - 1, () -> durationBox.setValue(d[1].equals("-1") ? "inf" : d[1]));
        }
        y += 22;
        levelBox = new EditBox(font, px + 54, y, 36, 18, Component.literal("Level"));
        levelBox.setMaxLength(3);
        levelBox.setValue(String.valueOf(s.level));
        levelBox.setTooltip(Tooltip.create(Component.literal("Level 1 to 255")));
        levelBox.setResponder(t -> cur().level = parseInt(t, cur().level, 1, 255));
        addRenderableWidget(levelBox);
        button("1", px + 94, y, 18, "Level I", () -> levelBox.setValue("1"));
        button("Max", px + 114, y, pw - 117, "Level 255, the highest Minecraft allows", () -> levelBox.setValue("255"));
        y += 22;
        int t3 = (pw - 8) / 3;
        toggle(px + 3, y, t3, "Particles", "Show swirling particles", () -> cur().particles, v -> cur().particles = v);
        toggle(px + 5 + t3, y, t3, "Ambient", "Faint particles, like from a beacon", () -> cur().ambient, v -> cur().ambient = v);
        toggle(px + 7 + 2 * t3, y, pw - 10 - 2 * t3, "Icon", "Show the effect's icon on screen", () -> cur().icon, v -> cur().icon = v);
        y += 22;
        int half = (pw - 8) / 2;
        Button apply = button("Apply", px + 3, y, half, () -> Net.apply(List.of(specFor(focus)), "Applied"));
        Button remove = button("Remove", px + 5 + half, y, half, () -> Net.remove(RemovePayload.LISTED, List.of(focus), "Removed " + Catalog.name(focus)));
        y += 20;
        Button refresh = button("Refresh", px + 3, y, half, "Restart its time, keeping its level if it's active", () -> {
            Spec sp = specFor(focus);
            MobEffectInstance a = Actions.active().get(focus);
            if (a != null) sp.level = a.getAmplifier() + 1;
            Net.apply(List.of(sp), "Refreshed");
        });
        Button copy = button("Copy command", px + 5 + half, y, half, "Copy an /effect command for this", () -> {
            minecraft.keyboardHandler.setClipboard(Net.command(specFor(focus)));
            toast("Command copied");
        });
        y += 20;
        button("Clear all", px + 3, y, half, "Remove every effect", () -> Net.remove(RemovePayload.ALL, List.of(), "Cleared all"));
        button(forLabel(), px + 5 + half, y, half, "Who gets the effects. Other players need operator", () -> {
            List<String> names = new ArrayList<>();
            names.add("");
            if (minecraft.getConnection() != null) {
                String me = minecraft.player.getName().getString();
                minecraft.getConnection().getOnlinePlayers().stream().map(p -> p.getProfile().name())
                        .filter(n -> !n.equalsIgnoreCase(me)).sorted(String.CASE_INSENSITIVE_ORDER).forEach(names::add);
            }
            Net.target = names.get((names.indexOf(Net.target) + 1) % names.size());
            rebuildWidgets();
        });
        boolean has = focus != null;
        apply.active = has; remove.active = has; refresh.active = has; copy.active = has;

        setInitialFocus(search);
        refilter();
    }

    private static String forLabel() { return "For: " + (Net.target.isEmpty() ? "Me" : Net.target); }

    private void toggle(int x, int y, int w, String label, String tip, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set) {
        Button[] b = new Button[1];
        b[0] = button((get.getAsBoolean() ? "\u2714 " : "\u2716 ") + label, x, y, w, tip, () -> {
            set.accept(!get.getAsBoolean());
            b[0].setMessage(Component.literal((get.getAsBoolean() ? "\u2714 " : "\u2716 ") + label));
            Config.save();
        });
    }

    private void refilter() {
        Config c = Config.get();
        shown.clear();
        suggestion = null;
        String q = search.getValue().trim().toLowerCase(Locale.ROOT);
        List<String> words = new ArrayList<>();
        String mod = null;
        for (String w : q.split("\\s+")) {
            if (w.isEmpty()) continue;
            if (w.startsWith("@")) mod = w.substring(1); else words.add(w);
        }
        Map<String, MobEffectInstance> active = Actions.active();
        List<Catalog.Info> base = new ArrayList<>();
        switch (c.lastCategory) {
            case "favorites" -> { for (String id : c.favorites) { Catalog.Info i = Catalog.byId(id); if (i != null) base.add(i); } }
            case "recent" -> { for (Spec s : c.recent) { Catalog.Info i = Catalog.byId(s.id); if (i != null) base.add(i); } }
            case "active" -> { for (Catalog.Info i : Catalog.all()) if (active.containsKey(i.id())) base.add(i); }
            case "all" -> base.addAll(Catalog.all());
            default -> { for (Catalog.Info i : Catalog.all()) if (i.tags().contains(c.lastCategory)) base.add(i); }
        }
        outer:
        for (Catalog.Info i : base) {
            if (mod != null && !i.namespace().startsWith(mod)) continue;
            for (String w : words) if (!i.search().contains(w)) continue outer;
            shown.add(i);
        }
        boolean keep = c.lastCategory.equals("recent") || c.lastCategory.equals("favorites");
        switch (Math.floorMod(c.sort, SORTS.length)) {
            case 1 -> shown.sort(Comparator.comparing(Catalog.Info::nameLower).reversed());
            case 2 -> shown.sort(Comparator.comparingInt((Catalog.Info i) -> i.category().ordinal()).thenComparing(Catalog.Info::nameLower));
            case 3 -> shown.sort(Comparator.comparingInt((Catalog.Info i) -> -i.category().ordinal()).thenComparing(Catalog.Info::nameLower));
            case 4 -> shown.sort(Comparator.comparingDouble(EffectsScreen::hue));
            default -> { if (!keep) shown.sort(Comparator.comparing(Catalog.Info::nameLower)); }
        }
        if (shown.isEmpty() && !words.isEmpty()) suggestion = suggest(String.join(" ", words));
    }

    private static double hue(Catalog.Info i) {
        float[] hsb = java.awt.Color.RGBtoHSB((i.color() >> 16) & 255, (i.color() >> 8) & 255, i.color() & 255, null);
        return hsb[0];
    }

    private static String suggest(String q) {
        String best = null;
        int bestD = Integer.MAX_VALUE;
        for (Catalog.Info i : Catalog.all()) {
            for (String part : (i.nameLower() + " " + i.nameLower().replace(" ", "")).split(" ")) {
                int d = dist(q, part);
                if (d < bestD) { bestD = d; best = i.nameLower(); }
            }
        }
        return bestD <= Math.max(2, q.length() / 3) ? best : null;
    }

    private static int dist(String a, String b) {
        int[] p = new int[b.length() + 1], c = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) p[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            c[0] = i;
            for (int j = 1; j <= b.length(); j++) c[j] = Math.min(Math.min(c[j - 1] + 1, p[j] + 1), p[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            int[] t = p; p = c; c = t;
        }
        return p[b.length()];
    }

    private int rowsVisible() { return Math.max(1, listH / Theme.row()); }

    private int maxScroll() { return Math.max(0, (shown.size() + cols - 1) / cols - rowsVisible()); }

    private int indexAt(double mx, double my) {
        if (mx < listX || mx >= listX + listW || my < listY || my >= listY + rowsVisible() * Theme.row()) return -1;
        int colW = listW / cols;
        int c = Math.min(cols - 1, (int) ((mx - listX) / colW)), r = (int) ((my - listY) / Theme.row());
        int idx = (scroll + r) * cols + c;
        return idx < shown.size() ? idx : -1;
    }

    private void setFocus(String id) {
        focus = id;
        rebuildWidgets();
    }

    private void toggleSelect(String id) {
        if (selection.remove(id) == null) selection.put(id, Config.get().defaults.withId(id));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        Config c = Config.get();
        drawTitle(g);
        Map<String, MobEffectInstance> active = Actions.active();
        if (c.lastCategory.equals("active") && minecraft.player.tickCount % 20 == 0) refilter();

        // Sidebar
        int rh = 14, sideRows = Math.max(1, (height - 24) / rh);
        panel(g, sideX - 2, 20, sideX + sideW + 2, 22 + sideRows * rh);
        sideScroll = Math.max(0, Math.min(sideScroll, Math.max(0, cats.size() - sideRows)));
        for (int k = 0; k < sideRows && sideScroll + k < cats.size(); k++) {
            Cat cat = cats.get(sideScroll + k);
            int y = 22 + k * rh;
            boolean sel = cat.key().equals(c.lastCategory);
            if (sel) g.fill(sideX, y, sideX + sideW, y + rh, Theme.accent());
            else if (mx >= sideX && mx < sideX + sideW && my >= y && my < y + rh) g.fill(sideX, y, sideX + sideW, y + rh, Theme.hover());
            int dot = switch (cat.key()) {
                case "positive" -> 0xFF7FD47F; case "negative" -> 0xFFFF7070; case "favorites" -> 0xFFFFD040;
                case "active" -> 0xFF60E0FF; default -> 0xFF888888;
            };
            g.fill(sideX + 3, y + 5, sideX + 7, y + 9, dot);
            g.text(font, fit(font, cat.label(), sideW - 14), sideX + 11, y + 3, sel ? 0xFFFFFFFF : Theme.text(), false);
            hots.add(new Hot(sideX, y, sideW, rh, 0, () -> { c.lastCategory = cat.key(); scroll = 0; Config.save(); refilter(); }));
        }

        // List
        panel(g, listX - 2, listY - 2, listX + listW + 2, listY + rowsVisible() * Theme.row() + 2);
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int colW = listW / cols, row = Theme.row(), ic = Theme.icon();
        Catalog.Info hovered = null;
        for (int k = 0; k < rowsVisible() * cols; k++) {
            int idx = scroll * cols + k;
            if (idx >= shown.size()) break;
            Catalog.Info i = shown.get(idx);
            int x = listX + (k % cols) * colW, y = listY + (k / cols) * row;
            boolean hover = mx >= x && mx < x + colW && my >= y && my < y + row;
            if (i.id().equals(focus)) g.fill(x, y, x + colW - 1, y + row, Theme.accent());
            else if (hover) g.fill(x, y, x + colW - 1, y + row, Theme.hover());
            if (hover) hovered = i;
            int cy = y + (row - 8) / 2;
            g.fill(x + 2, cy, x + 10, cy + 8, 0xFF000000);
            if (selection.containsKey(i.id())) g.fill(x + 3, cy + 1, x + 9, cy + 7, 0xFF60E060);
            icon(g, i.id(), x + 13, y + (row - ic) / 2, ic);
            MobEffectInstance a = active.get(i.id());
            String right = (Config.isFavorite(i.id()) ? "\u2605" : "") + (a != null ? " " + Spec.roman(a.getAmplifier() + 1) : "");
            int rw = font.width(right);
            g.text(font, fit(font, i.name(), colW - ic - 20 - rw), x + ic + 16, y + (row - 8) / 2,
                    i.id().equals(focus) ? 0xFFFFFFFF : Catalog.categoryColor(i.category()), false);
            if (!right.isEmpty()) g.text(font, right, x + colW - rw - 3, y + (row - 8) / 2, a != null ? 0xFF60E0FF : 0xFFFFD040, false);
        }
        if (maxScroll() > 0) {
            int th = rowsVisible() * row, bh = Math.max(8, th * rowsVisible() / Math.max(1, (shown.size() + cols - 1) / cols));
            int bY = listY + (th - bh) * scroll / maxScroll();
            g.fill(listX + listW, bY, listX + listW + 2, bY + bh, 0xFFAAAAAA);
        }
        int fy = listY + rowsVisible() * row + 4;
        String info = shown.size() + " shown, " + selection.size() + " ticked";
        g.text(font, info, listX, fy, Theme.dim(), false);
        if (suggestion != null) {
            link(g, "Did you mean " + suggestion + "?", listX + font.width(info) + 8, fy, Theme.link(), () -> search.setValue(suggestion));
        } else if (search.getValue().isEmpty() && !c.searchHistory.isEmpty()) {
            int x = listX + font.width(info) + 8;
            for (String h : c.searchHistory) {
                if (x + font.width(h) > listX + listW - 30) break;
                link(g, h, x, fy, Theme.link(), () -> search.setValue(h));
                x += font.width(h) + 6;
            }
            if (x + 24 <= listX + listW) link(g, "[x]", x, fy, 0xFFCC6666, () -> { c.searchHistory.clear(); Config.save(); });
        }

        // Settings panel
        panel(g, px - 2, 20, px + pw + 2, height - 4);
        if (focus == null) {
            g.textWithWordWrap(font, FormattedText.of("Click an effect to see what it does and set it up. Tick the boxes to pick several at once."),
                    px + 4, 26, pw - 8, Theme.dim(), false);
        } else {
            Catalog.Info i = Catalog.byId(focus);
            if (i != null) {
                icon(g, i.id(), px + 3, 24, 18);
                g.text(font, fit(font, i.name(), pw - 40), px + 25, 24, Catalog.categoryColor(i.category()), false);
                g.text(font, fit(font, i.id(), pw - 40), px + 25, 34, Theme.faint(), false);
                g.fill(px + pw - 12, 24, px + pw - 3, 33, 0xFF000000 | i.color());
                List<FormattedCharSequence> lines = font.split(FormattedText.of(i.description()), pw - 8);
                for (int k = 0; k < Math.min(4, lines.size()); k++) g.text(font, lines.get(k), px + 4, 46 + k * 10, Theme.text(), false);
                MobEffectInstance a = active.get(i.id());
                g.text(font, a == null ? "Not active" : "Active: " + Spec.roman(a.getAmplifier() + 1) + ", " + EffectHud.time(a),
                        px + 4, 88, a == null ? Theme.faint() : 0xFF60E0FF, false);
            }
        }
        boolean own = focus != null && selection.containsKey(focus);
        g.text(font, own ? "Settings for this ticked effect" : "Settings for new effects", px + 4, 102, own ? 0xFF60E060 : Theme.dim(), false);
        g.text(font, "Time", px + 4, 121, Theme.dim(), false);
        g.text(font, "Level", px + 4, 163, Theme.dim(), false);
        drawToast(g, listX + listW / 2, listY + rowsVisible() * Theme.row() - 14);

        if (applySelButton.isHovered() && !selection.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("Will apply:").withStyle(ChatFormatting.GRAY));
            for (Spec s : selection.values()) {
                lines.add(Component.literal(Catalog.name(s.id) + " " + Spec.roman(s.level) + " - " + Spec.durationText(s.seconds)));
                if (lines.size() > 14) { lines.add(Component.literal("+" + (selection.size() - 14) + " more")); break; }
            }
            g.setComponentTooltipForNextFrame(font, lines, mx, my);
        } else if (hovered != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(hovered.name()));
            lines.add(Component.literal(hovered.id()).withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("Left: open  Right: apply now  Middle/F: favorite").withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Shift-click or the box: tick for Apply ticked").withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, lines, mx, my);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        int idx = indexAt(event.x(), event.y());
        if (idx < 0) return false;
        Catalog.Info i = shown.get(idx);
        int colX = listX + (int) ((event.x() - listX) / (listW / cols)) * (listW / cols);
        if (event.button() == 2) {
            Config.toggleFavorite(i.id());
            if (Config.get().lastCategory.equals("favorites")) refilter();
        } else if (event.button() == 1) {
            Net.apply(List.of(specFor(i.id())), "Applied");
        } else if (event.hasShiftDown() || event.hasControlDown() || event.x() < colX + 12) {
            toggleSelect(i.id());
            if (i.id().equals(focus)) rebuildWidgets();
        } else {
            setFocus(i.id());
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (getFocused() != search && getFocused() != durationBox && getFocused() != levelBox && focus != null) {
            switch (event.key()) {
                case 70 -> { Config.toggleFavorite(focus); return true; }
                case 32 -> { toggleSelect(focus); rebuildWidgets(); return true; }
                case 257, 335 -> { Net.apply(List.of(specFor(focus)), "Applied"); return true; }
                case 264, 265 -> {
                    int at = -1;
                    for (int k = 0; k < shown.size(); k++) if (shown.get(k).id().equals(focus)) at = k;
                    int next = Math.max(0, Math.min(shown.size() - 1, at + (event.key() == 264 ? cols : -cols)));
                    if (!shown.isEmpty()) {
                        int r = next / cols;
                        if (r < scroll) scroll = r;
                        if (r >= scroll + rowsVisible()) scroll = r - rowsVisible() + 1;
                        setFocus(shown.get(next).id());
                    }
                    return true;
                }
                default -> { }
            }
        }
        if (getFocused() == search && (event.key() == 257 || event.key() == 335)) {
            Config.addSearch(search.getValue());
            if (!shown.isEmpty()) setFocus(shown.get(0).id());
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) {
            if (mx < listX - 2) sideScroll -= (int) Math.signum(sy) * 2;
            else if (mx < px) scroll -= (int) Math.signum(sy) * 2;
            else return super.mouseScrolled(mx, my, sx, sy);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
