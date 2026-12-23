package dev.itemgiver.client;

import dev.itemgiver.GiveMode;
import dev.itemgiver.ItemGiver;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Supplier;

/** The main Item Giver menu: categories on the left, a searchable, sortable item grid on the right. */
public class ItemGiverScreen extends BaseScreen {
    private record Cat(String key, Component name, ItemStack icon, Supplier<List<Catalog.Entry>> entries) {}
    private record Zone(int x, int y, int w, int h, Runnable action) {
        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private static final String[] SORTS = {"Creative order", "A to Z", "Z to A", "Rarity", "Mod"};
    private static final int SLOT = 18;
    private static final int SIDE_W = 118;
    private static final int ROW_H = 18;
    private static final Random RANDOM = new Random();

    private final List<Cat> cats = new ArrayList<>();
    private final List<Catalog.Entry> shown = new ArrayList<>();
    private final List<Zone> zones = new ArrayList<>();
    private Cat cat;
    private EditBox search;
    private EditBox countBox;
    private Button sortButton, modeButton, actionButton, closeButton;
    private int scrollRow, sideScroll, sel = -1;
    private int cols, rows, gridX, gridY, sideX, sideY, sideRows;
    private String suggestion;
    private String toast;
    private long toastUntil;

    private final Kit addTo;
    private final Screen back;
    private Button forButton;

    public ItemGiverScreen() {
        this(null, null);
    }

    /** Opens the menu in "add to kit" mode: clicks add items to the kit instead of giving them. */
    public ItemGiverScreen(Kit addTo, Screen back) {
        super(addTo == null ? "Item Giver" : "Adding to kit: " + addTo.name);
        this.addTo = addTo;
        this.back = back;
    }

    private void buildCats() {
        cats.clear();
        cats.add(new Cat("all", Component.literal("All items"), new ItemStack(Items.CHEST), Catalog::all));
        cats.add(new Cat("favorites", Component.literal("Favorites"), new ItemStack(Items.NETHER_STAR),
                () -> ClientConfig.favorites.stream().map(Catalog::entryFor).toList()));
        cats.add(new Cat("recent", Component.literal("Recently given"), new ItemStack(Items.CLOCK),
                () -> ClientConfig.recent.stream().map(Catalog::entryFor).toList()));
        for (Catalog.Category c : Catalog.tabs()) {
            cats.add(new Cat(c.key(), c.name(), c.icon(), c::entries));
        }
        if (!Catalog.other().isEmpty()) {
            cats.add(new Cat("other", Component.literal("Not in creative tabs"), new ItemStack(Items.BUNDLE), Catalog::other));
        }
        cats.add(new Cat("hidden", Component.literal("Hidden blocks"), ItemGiver.placerFor(Blocks.END_PORTAL, 1), Catalog::hidden));
        cat = cats.get(0);
        for (Cat c : cats) if (c.key().equals(ClientConfig.lastCategory)) cat = c;
    }

    @Override
    protected void init() {
        ClientConfig.load();
        ClientConfig.decodeItems();
        buildCats();

        sideX = 6;
        sideY = 22;
        gridX = sideX + SIDE_W + 8;
        cols = Math.max(5, Math.min(20, (width - gridX - 14) / SLOT));
        int gridW = cols * SLOT;
        gridY = 70;
        rows = Math.max(3, (height - gridY - 32) / SLOT);
        sideRows = Math.max(3, (gridY + rows * SLOT - sideY) / ROW_H);

        search = new EditBox(font, gridX, 22, gridW - 48, 18, Component.literal("Search"));
        search.setHint(Component.literal("Search name, ID, enchant... (@mod)").withStyle(ChatFormatting.DARK_GRAY));
        search.setMaxLength(100);
        search.setValue(ClientConfig.lastSearch);
        search.setResponder(s -> { ClientConfig.lastSearch = s; scrollRow = 0; sel = -1; refilter(); });
        addRenderableWidget(search);

        countBox = new EditBox(font, gridX + gridW - 36, 22, 36, 18, Component.literal("Amount"));
        countBox.setMaxLength(4);
        countBox.setValue(ClientConfig.amount);
        countBox.setResponder(s -> ClientConfig.amount = s);
        countBox.setTooltip(Tooltip.create(Component.literal("How many to give on left-click (max 2304)")));
        addRenderableWidget(countBox);

        int bx = gridX, gap = 3;
        int w1 = (int) (gridW * 0.27), w2 = (int) (gridW * 0.27), w3 = (int) (gridW * 0.24);
        int w4 = gridW - w1 - w2 - w3 - gap * 3;
        sortButton = addRenderableWidget(Button.builder(Component.literal(sortLabel()), b -> {
            ClientConfig.sort = (ClientConfig.sort + 1) % SORTS.length;
            b.setMessage(Component.literal(sortLabel()));
            ClientConfig.save();
            refilter();
        }).bounds(bx, 44, w1, 18).tooltip(Tooltip.create(Component.literal("Change the sort order"))).build());
        bx += w1 + gap;
        modeButton = addRenderableWidget(Button.builder(Component.literal(modeLabel()), b -> {
            ClientConfig.giveMode = GiveMode.byId(ClientConfig.giveMode).next().ordinal();
            b.setMessage(Component.literal(modeLabel()));
            ClientConfig.save();
        }).bounds(bx, 44, w2, 18).tooltip(Tooltip.create(Component.literal(
                "Where items go: your inventory, dropped at your feet, into your hand (the held item moves to your inventory), or your ender chest"))).build());
        bx += w2 + gap;
        forButton = addRenderableWidget(Button.builder(Component.literal(forLabel()), b -> {
            List<String> names = new ArrayList<>();
            names.add("");
            if (minecraft.getConnection() != null) {
                String me = minecraft.player == null ? "" : minecraft.player.getName().getString();
                minecraft.getConnection().getOnlinePlayers().stream().map(pi -> pi.getProfile().name())
                        .filter(n -> !n.equalsIgnoreCase(me)).sorted(String.CASE_INSENSITIVE_ORDER).forEach(names::add);
            }
            int i = names.indexOf(ClientConfig.recipient);
            ClientConfig.recipient = names.get((i + 1) % names.size());
            b.setMessage(Component.literal(forLabel()));
        }).bounds(bx, 44, w3, 18).tooltip(Tooltip.create(Component.literal(
                "Who gets the items: you, or another online player (click to cycle)"))).build());
        bx += w3 + gap;
        actionButton = addRenderableWidget(Button.builder(Component.literal("Random"), b -> categoryAction())
                .bounds(bx, 44, w4, 18).build());

        if (addTo == null) addNav(0);
        else addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width - 66, 2, 60, 16).build());
        setInitialFocus(search);
        refilter();
    }

    private String sortLabel() { return "Sort: " + SORTS[Math.floorMod(ClientConfig.sort, SORTS.length)]; }
    private String modeLabel() { return "To: " + GiveMode.byId(ClientConfig.giveMode).label; }
    private String forLabel() { return "For: " + (ClientConfig.recipient.isEmpty() ? "Me" : ClientConfig.recipient); }

    private void updateActionButton() {
        boolean list = cat.key().equals("favorites") || cat.key().equals("recent");
        actionButton.setMessage(Component.literal(list ? "Give all" : "Random"));
        actionButton.setTooltip(Tooltip.create(Component.literal(list
                ? "Give every item in this list (amount box applies to each)"
                : "Give a random item from what's shown")));
        actionButton.active = !shown.isEmpty();
    }

    private void categoryAction() {
        if (shown.isEmpty()) return;
        if (cat.key().equals("favorites") || cat.key().equals("recent")) {
            int n = amount();
            for (Catalog.Entry e : new ArrayList<>(shown)) Giver.give(e.stack, n);
            showToast("Gave " + shown.size() + " items");
        } else {
            Catalog.Entry e = shown.get(RANDOM.nextInt(shown.size()));
            if (Giver.give(e.stack, amount())) showToast("Random: " + e.stack.getHoverName().getString());
        }
        afterGive();
    }

    private void afterGive() {
        if (ClientConfig.closeAfterGive && addTo == null) onClose();
        else if (cat.key().equals("recent")) refilter();
    }

    private void showToast(String s) {
        toast = s;
        toastUntil = System.currentTimeMillis() + 2500;
    }

    private void refilter() {
        shown.clear();
        suggestion = null;
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        List<String> words = new ArrayList<>();
        String mod = null;
        for (String w : q.split("\\s+")) {
            if (w.isEmpty()) continue;
            if (w.startsWith("@")) mod = w.substring(1); else words.add(w);
        }
        outer:
        for (Catalog.Entry e : cat.entries().get()) {
            if (mod != null && !e.namespace.startsWith(mod)) continue;
            for (String w : words) if (!e.search.contains(w)) continue outer;
            shown.add(e);
        }
        boolean keepOrder = cat.key().equals("favorites") || cat.key().equals("recent");
        switch (Math.floorMod(ClientConfig.sort, SORTS.length)) {
            case 1 -> shown.sort(Comparator.comparing(e -> e.nameLower));
            case 2 -> shown.sort(Comparator.comparing((Catalog.Entry e) -> e.nameLower).reversed());
            case 3 -> shown.sort(Comparator.comparing((Catalog.Entry e) -> -e.stack.getRarity().ordinal())
                    .thenComparing(e -> e.nameLower));
            case 4 -> shown.sort(Comparator.comparing((Catalog.Entry e) -> e.namespace.equals("minecraft") ? "" : e.namespace)
                    .thenComparingInt(e -> keepOrder ? 0 : e.order));
            default -> {
                if (!keepOrder) shown.sort(Comparator.comparingInt(e -> e.order));
            }
        }
        if (shown.isEmpty() && !words.isEmpty()) suggestion = suggest(String.join(" ", words));
        if (sel >= shown.size()) sel = shown.size() - 1;
        clampScroll();
        if (actionButton != null) updateActionButton();
    }

    /** Closest item name to a search that found nothing (typo help). */
    private static String suggest(String q) {
        String best = null;
        int bestD = Integer.MAX_VALUE;
        for (Catalog.Entry e : Catalog.all()) {
            String n = e.nameLower;
            int d = distance(q, n.length() > q.length() + 2 ? n.substring(0, q.length()) : n);
            for (String part : n.split(" ")) d = Math.min(d, distance(q, part));
            if (d < bestD) { bestD = d; best = n; }
        }
        return bestD <= Math.max(2, q.length() / 3) ? best : null;
    }

    private static int distance(String a, String b) {
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + c);
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + cols - 1) / cols - rows);
    }

    private void clampScroll() {
        scrollRow = Math.max(0, Math.min(scrollRow, maxScroll()));
        sideScroll = Math.max(0, Math.min(sideScroll, Math.max(0, cats.size() - sideRows)));
    }

    private int amount() {
        try {
            return Math.max(1, Math.min(2304, Integer.parseInt(countBox.getValue().trim())));
        } catch (Exception e) {
            return 1;
        }
    }

    private int indexAt(double mx, double my) {
        if (mx < gridX || my < gridY) return -1;
        int c = (int) ((mx - gridX) / SLOT), r = (int) ((my - gridY) / SLOT);
        if (c >= cols || r >= rows) return -1;
        int idx = (scrollRow + r) * cols + c;
        return idx < shown.size() ? idx : -1;
    }

    private void selectCat(Cat c) {
        cat = c;
        ClientConfig.lastCategory = c.key();
        ClientConfig.save();
        scrollRow = 0;
        sel = -1;
        refilter();
    }

    private static String trim(net.minecraft.client.gui.Font font, String s, int w) {
        if (font.width(s) <= w) return s;
        while (s.length() > 1 && font.width(s + "...") > w) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        zones.clear();
        int gridW = cols * SLOT, gridH = rows * SLOT;
        drawTitle(g);

        // Sidebar
        int sideH = sideRows * ROW_H;
        g.fill(sideX - 2, sideY - 2, sideX + SIDE_W + 2, sideY + sideH + 2, 0xC0101010);
        for (int i = 0; i < sideRows; i++) {
            int idx = sideScroll + i;
            if (idx >= cats.size()) break;
            Cat c = cats.get(idx);
            int y = sideY + i * ROW_H;
            boolean hover = mx >= sideX && mx < sideX + SIDE_W && my >= y && my < y + ROW_H;
            if (c == cat) g.fill(sideX, y, sideX + SIDE_W, y + ROW_H, 0x80406090);
            else if (hover) g.fill(sideX, y, sideX + SIDE_W, y + ROW_H, 0x40FFFFFF);
            g.item(c.icon(), sideX + 1, y + 1);
            g.text(font, trim(font, c.name().getString(), SIDE_W - 22), sideX + 20, y + 5, c == cat ? 0xFFFFFF80 : 0xFFE0E0E0);
            final Cat fc = c;
            zones.add(new Zone(sideX, y, SIDE_W, ROW_H, () -> selectCat(fc)));
        }
        if (cats.size() > sideRows) {
            int barH = Math.max(8, sideH * sideRows / cats.size());
            int barY = sideY + (sideH - barH) * sideScroll / Math.max(1, cats.size() - sideRows);
            g.fill(sideX + SIDE_W, barY, sideX + SIDE_W + 2, barY + barH, 0xFFAAAAAA);
        }

        // Grid
        g.text(font, "x", gridX + gridW - 44, 27, 0xFFAAAAAA);
        g.fill(gridX - 4, gridY - 4, gridX + gridW + 4, gridY + gridH + 4, 0xC0101010);
        Catalog.Entry hovered = null;
        int start = scrollRow * cols;
        for (int i = 0; i < rows * cols; i++) {
            int idx = start + i;
            if (idx >= shown.size()) break;
            Catalog.Entry e = shown.get(idx);
            int x = gridX + (i % cols) * SLOT, y = gridY + (i / cols) * SLOT;
            boolean hover = mx >= x && mx < x + SLOT && my >= y && my < y + SLOT;
            int bg = ClientConfig.isFavorite(e.stack) ? 0x70C8A000 : e.hidden ? 0x60602080 : 0x40FFFFFF;
            g.fill(x, y, x + SLOT - 1, y + SLOT - 1, bg);
            if (hover) {
                g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0x80FFFFFF);
                hovered = e;
            }
            if (idx == sel) g.outline(x - 1, y - 1, SLOT + 1, SLOT + 1, 0xFFFFFFFF);
            g.item(e.stack, x + 1, y + 1);
        }
        if (maxScroll() > 0) {
            int barH = Math.max(10, gridH * rows / Math.max(rows, (shown.size() + cols - 1) / cols));
            int barY = gridY + (gridH - barH) * scrollRow / maxScroll();
            g.fill(gridX + gridW + 6, barY, gridX + gridW + 9, barY + barH, 0xFFAAAAAA);
        }

        // Footer
        int fy = gridY + gridH + 8;
        String info = shown.size() + (shown.size() == 1 ? " item" : " items") + " in " + cat.name().getString();
        g.text(font, info, gridX, fy, 0xFFAAAAAA);
        int fx = gridX + font.width(info) + 12;
        if (suggestion != null) {
            g.text(font, "Did you mean ", fx, fy, 0xFFAAAAAA);
            int sx = fx + font.width("Did you mean ");
            String s = suggestion + "?";
            g.text(font, s, sx, fy, 0xFF80C0FF);
            final String sug = suggestion;
            zones.add(new Zone(sx, fy - 2, font.width(s), 12, () -> search.setValue(sug)));
        } else if (search.getValue().isEmpty() && !ClientConfig.searchHistory.isEmpty()) {
            String lbl = "Recent searches: ";
            g.text(font, lbl, fx, fy, 0xFF777777);
            int x = fx + font.width(lbl);
            int limit = gridX + gridW;
            for (String h : ClientConfig.searchHistory) {
                int w = font.width(h);
                if (x + w + font.width("  [clear]") > limit) break;
                g.text(font, h, x, fy, 0xFF80C0FF);
                final String fh = h;
                zones.add(new Zone(x, fy - 2, w, 12, () -> search.setValue(fh)));
                x += w + 8;
            }
            g.text(font, "[clear]", x, fy, 0xFFCC6666);
            zones.add(new Zone(x, fy - 2, font.width("[clear]"), 12, () -> { ClientConfig.searchHistory.clear(); ClientConfig.save(); }));
        }
        if (addTo == null) {
            String ca = (ClientConfig.closeAfterGive ? "[x]" : "[ ]") + " Close after giving";
            int cax = gridX + gridW - font.width(ca);
            g.text(font, ca, cax, fy + 11, 0xFFAAAAAA);
            zones.add(new Zone(cax, fy + 9, font.width(ca), 12, () -> { ClientConfig.closeAfterGive = !ClientConfig.closeAfterGive; ClientConfig.save(); }));
        } else {
            g.text(font, "Click items to add them to the kit (left: amount, shift: stack, right: 1)", gridX, fy + 11, 0xFFFFD080);
        }
        if (toast != null && System.currentTimeMillis() < toastUntil) {
            int tw = font.width(toast);
            g.fill(gridX + gridW / 2 - tw / 2 - 4, gridY + gridH - 15, gridX + gridW / 2 + tw / 2 + 4, gridY + gridH - 1, 0xC0000000);
            g.centeredText(font, toast, gridX + gridW / 2, gridY + gridH - 12, 0xFF80FF80);
        }

        if (hovered != null) {
            List<Component> lines = new ArrayList<>();
            try {
                lines.addAll(Screen.getTooltipFromItem(minecraft, hovered.stack));
            } catch (Throwable t) {
                lines.add(hovered.stack.getHoverName());
            }
            lines.add(Component.literal(hovered.id).withStyle(ChatFormatting.DARK_GRAY));
            if (hovered.hidden) {
                lines.add(Component.literal("Hidden block: no normal item. Right-click a block to place it.")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            lines.add(Component.literal("Left: give " + amount() + "  Shift: full stack  Right: give 1").withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal((ClientConfig.isFavorite(hovered.stack) ? "Middle-click/F: unfavorite" : "Middle-click/F: favorite")
                    + "  Ctrl+click/E: customize").withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, lines, mx, my);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        for (Zone z : new ArrayList<>(zones)) {
            if (z.hit(event.x(), event.y())) {
                z.action().run();
                return true;
            }
        }
        int idx = indexAt(event.x(), event.y());
        if (idx < 0) return false;
        setFocused(null);
        sel = idx;
        act(shown.get(idx), event.button(), event.hasShiftDown(), event.hasControlDown());
        return true;
    }

    private void act(Catalog.Entry e, int button, boolean shift, boolean ctrl) {
        if (!search.getValue().isBlank()) ClientConfig.addSearch(search.getValue());
        if (button == 2) {
            toggleFavorite(e);
            return;
        }
        if (button == 0 && ctrl) {
            edit(e);
            return;
        }
        int count = button == 1 ? 1 : shift ? Math.max(1, e.stack.getMaxStackSize()) : amount();
        if (addTo != null) {
            addTo.add(e.stack, count);
            ClientConfig.save();
            showToast("Added " + count + " x " + e.stack.getHoverName().getString() + " to " + addTo.name);
            return;
        }
        if (Giver.give(e.stack, count)) afterGive();
    }

    private void toggleFavorite(Catalog.Entry e) {
        boolean was = ClientConfig.isFavorite(e.stack);
        ClientConfig.toggleFavorite(e.stack);
        showToast((was ? "Removed from favorites: " : "Added to favorites: ") + e.stack.getHoverName().getString());
        if (cat.key().equals("favorites")) refilter();
    }

    private void edit(Catalog.Entry e) {
        ClientConfig.save();
        minecraft.gui.setScreen(new ItemEditorScreen(this, e.stack));
    }

    private void ensureVisible() {
        if (sel < 0) return;
        int r = sel / cols;
        if (r < scrollRow) scrollRow = r;
        if (r >= scrollRow + rows) scrollRow = r - rows + 1;
        clampScroll();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        boolean inSearch = getFocused() == search;
        boolean inCount = getFocused() == countBox;
        if (inSearch && (key == 264 || key == 257 || key == 335)) { // down / enter: move into the grid
            if (!search.getValue().isBlank()) ClientConfig.addSearch(search.getValue());
            if (!shown.isEmpty()) {
                setFocused(null);
                search.setFocused(false);
                sel = Math.max(0, Math.min(sel, shown.size() - 1));
                ensureVisible();
            }
            return true;
        }
        if (!inSearch && !inCount && !shown.isEmpty()) {
            int n = shown.size();
            switch (key) {
                case 262 -> { sel = Math.min(n - 1, sel + 1); ensureVisible(); return true; }
                case 263 -> { sel = Math.max(0, sel - 1); ensureVisible(); return true; }
                case 264 -> { sel = Math.min(n - 1, sel < 0 ? 0 : sel + cols); ensureVisible(); return true; }
                case 265 -> {
                    if (sel < cols) { sel = -1; setFocused(search); search.setFocused(true); }
                    else { sel -= cols; ensureVisible(); }
                    return true;
                }
                case 257, 335 -> { if (sel >= 0) act(shown.get(sel), 0, event.hasShiftDown(), false); return true; }
                case 70 -> { if (sel >= 0) toggleFavorite(shown.get(sel)); return true; }
                case 69 -> { if (sel >= 0) edit(shown.get(sel)); return true; }
                default -> { }
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) {
            if (mx < gridX - 4) sideScroll -= (int) Math.signum(sy) * 2;
            else scrollRow -= (int) Math.signum(sy) * 3;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        if (back != null) minecraft.gui.setScreen(back);
        else super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
