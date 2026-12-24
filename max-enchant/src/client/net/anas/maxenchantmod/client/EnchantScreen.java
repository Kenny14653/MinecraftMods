package net.anas.maxenchantmod.client;

import net.anas.maxenchantmod.Slots;
import net.anas.maxenchantmod.network.EnchantPayload;
import net.anas.maxenchantmod.network.QuickPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Enchant the item you hold (or wear): pick enchantments and levels, preview, then apply. */
public class EnchantScreen extends Base {
    private static final String[] SILK = {"Random", "Silk Touch", "Fortune"};
    private static final int[] LEVELS = {1, 5, 10, 25, 50, 100, 255};
    private static final Random R = new Random();

    /** The planned enchantments for the target item. */
    static final LinkedHashMap<String, Integer> plan = new LinkedHashMap<>();
    static boolean dirty;
    static int target = Slots.MAIN_HAND;
    static String selected;
    static Map<String, Integer> copied;
    static int copiedFrom = -1;
    private static int scroll, sideScroll;
    private static String lastSeen = "";

    private record Cat(String key, String label) {}
    private final List<Cat> cats = new ArrayList<>();
    private final List<Catalog.Info> shown = new ArrayList<>();
    private EditBox search;
    private int sideW = 86, listX, listW, listY = 42, px, pw;

    public EnchantScreen() { super("Max Enchant", 0); }

    static ItemStack item() {
        var p = net.minecraft.client.Minecraft.getInstance().player;
        return p == null ? ItemStack.EMPTY : Slots.get(p, target);
    }

    private static Map<String, Integer> current(ItemStack s) {
        Map<String, Integer> out = new LinkedHashMap<>();
        ItemEnchantments e = EnchantmentHelper.getEnchantmentsForCrafting(s);
        for (var entry : e.entrySet()) entry.getKey().unwrapKey().ifPresent(k -> out.put(k.identifier().toString(), entry.getIntValue()));
        return out;
    }

    /** Keeps the plan in step with the item until you start changing it. */
    private static void sync() {
        ItemStack s = item();
        String seen = s.getItem() + "|" + current(s);
        if (!dirty && !seen.equals(lastSeen)) {
            plan.clear();
            plan.putAll(current(s));
        }
        lastSeen = seen;
    }

    static void revert() {
        dirty = false;
        lastSeen = "";
        sync();
    }

    static void send(List<EnchantPayload.Target> targets) {
        if (!Rules.installed()) return;
        ClientPlayNetworking.send(new EnchantPayload(targets));
    }

    static EnchantPayload.Target targetFor(int slot, Map<String, Integer> enchants, boolean replace) {
        List<String> ids = new ArrayList<>(enchants.keySet());
        List<Integer> levels = new ArrayList<>(enchants.values());
        return new EnchantPayload.Target(slot, replace, ids, levels);
    }

    private void apply() {
        if (item().isEmpty()) { toast("No item in " + Slots.name(target)); return; }
        send(List.of(targetFor(target, plan, true)));
        Store.addRecent(plan);
        Store.save();
        dirty = false;
        lastSeen = "";
    }

    @Override
    protected void init() {
        Store st = Store.get();
        addNav();
        cats.clear();
        cats.add(new Cat("fits", "Fits this item"));
        cats.add(new Cat("all", "All"));
        cats.add(new Cat("planned", "On this item"));
        cats.add(new Cat("favorites", "Favorites"));
        cats.add(new Cat("recent", "Recently used"));
        Catalog.CATEGORIES.forEach((k, v) -> cats.add(new Cat(k, v)));
        pw = Math.max(170, Math.min(200, (int) (width * 0.36)));
        px = width - pw - 6;
        listX = 6 + sideW + 6;
        listW = px - listX - 8;

        search = new EditBox(font, listX, 22, listW, 16, Component.literal("Search"));
        search.setHint(Component.literal("Search enchantments...").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(st.search);
        search.setResponder(s -> { st.search = s; scroll = 0; });
        addRenderableWidget(search);

        int y = 22;
        int idx = 0;
        for (int k = 0; k < Slots.EQUIPMENT.length; k++) if (Slots.EQUIPMENT[k] == target) idx = k;
        final int fidx = idx;
        button("Item: " + Slots.EQUIPMENT_NAMES[idx], px, y, pw, "Which item to enchant (click to switch)", () -> {
            target = Slots.EQUIPMENT[(fidx + 1) % Slots.EQUIPMENT.length];
            revert();
            rebuildWidgets();
        });
        int b4 = (pw - 9) / 4, by = 162;
        int lw = (pw - 7 * 2) / 8;
        for (int k = 0; k < LEVELS.length; k++) {
            int lv = LEVELS[k];
            button(String.valueOf(lv), px + k * (lw + 2), by - 20, lw, "Set the picked enchantment to level " + lv, () -> setSelected(lv));
        }
        button("Max", px + 7 * (lw + 2), by - 20, pw - 7 * (lw + 2), "Highest level allowed", () -> {
            Catalog.Info i = Catalog.byId(selected);
            if (i != null) setSelected(Rules.maxFor(i));
        });
        button("Apply", px, by, b4, "Put the planned enchantments on the item", this::apply);
        button("Undo", px + b4 + 3, by, b4, "Forget your changes and show the item as it is", EnchantScreen::revert);
        button("J now", px + 2 * (b4 + 3), by, b4, "Do what J does: put the ticked (J) enchantments on this item at max level", () -> {
            if (item().isEmpty()) { toast("No item in " + Slots.name(target)); return; }
            JPicks.apply(target);
            revert();
        });
        button("Clear", px + 3 * (b4 + 3), by, pw - 3 * (b4 + 3), "Right away: remove every enchantment", () -> {
            if (Rules.installed()) ClientPlayNetworking.send(new QuickPayload(QuickPayload.CLEAR, target, 0));
            revert();
        });
        by += 20;
        button("Random", px, by, b4, "Random levels (between the two numbers below) for the planned enchantments, or random fitting ones if none", this::randomize);
        button("\u00d7" + st.multiplier, px + b4 + 3, by, b4, "Multiply every planned level by the number below", () -> {
            plan.replaceAll((k, v) -> Math.min(capOf(k), Math.max(1, v * st.multiplier)));
            dirty = true;
        });
        button("Copy", px + 2 * (b4 + 3), by, b4, "Remember this item's enchantments", () -> {
            copied = current(item());
            copiedFrom = target;
            toast("Copied " + copied.size() + " enchantments from " + Slots.name(target));
        });
        button("Paste", px + 3 * (b4 + 3), by, pw - 3 * (b4 + 3), "Add the copied enchantments to the plan", () -> {
            if (copied == null) { toast("Copy something first"); return; }
            plan.putAll(copied);
            dirty = true;
        });
        by += 20;
        button("Move here", px, by, b4 + b4 / 2, "Take the copied enchantments off the item you copied from and put them on this one", () -> {
            if (copied == null || copiedFrom == target) { toast("Copy from a different item first"); return; }
            Map<String, Integer> remove = new LinkedHashMap<>();
            copied.keySet().forEach(k -> remove.put(k, 0));
            send(List.of(targetFor(target, copied, false), targetFor(copiedFrom, remove, false)));
            toast("Moved from " + Slots.name(copiedFrom));
            copied = null;
            revert();
        });
        button("Save preset", px + b4 + b4 / 2 + 3, by, b4 + b4 / 2, "Save the plan as a preset (Presets page)", () -> {
            if (plan.isEmpty()) { toast("Plan some enchantments first"); return; }
            Store.Preset p = new Store.Preset();
            p.name = "My Preset " + (st.presets.size() + 1);
            p.enchants.putAll(plan);
            st.presets.add(p);
            Store.save();
            toast("Saved as \"" + p.name + "\"");
        });
        int sx = px + 2 * (b4 + b4 / 2) + 6;
        button("Silk: " + SILK[st.silk].split(" ")[0], sx, by, px + pw - sx, "When J picks for you: Silk Touch, Fortune, or one at random each time", () -> {
            st.silk = (st.silk + 1) % 3; Store.save(); rebuildWidgets();
        });
        by += 22;
        EditBox mn = box(px + 40, by, 28, st.randomMin, v -> st.randomMin = v, "Lowest random level");
        EditBox mx = box(px + 84, by, 28, st.randomMax, v -> st.randomMax = v, "Highest random level");
        EditBox mul = box(px + pw - 28, by, 28, st.multiplier, v -> { st.multiplier = v; }, "Number to multiply by");
        mn.setMaxLength(3); mx.setMaxLength(3); mul.setMaxLength(3);
        sync();
    }

    private EditBox box(int x, int y, int w, int value, java.util.function.IntConsumer set, String tip) {
        EditBox b = new EditBox(font, x, y, w, 16, Component.literal(tip));
        b.setValue(String.valueOf(value));
        b.setTooltip(Tooltip.create(Component.literal(tip)));
        b.setResponder(s -> { set.accept(parseInt(s, value, 1, 255)); Store.save(); });
        return addRenderableWidget(b);
    }

    private static int capOf(String id) {
        Catalog.Info i = Catalog.byId(id);
        return i == null ? 255 : Rules.capFor(i);
    }

    private void setSelected(int level) {
        if (selected == null) { toast("Click an enchantment first"); return; }
        plan.put(selected, Math.max(1, Math.min(capOf(selected), level)));
        dirty = true;
    }

    private void randomize() {
        Store st = Store.get();
        int lo = Math.min(st.randomMin, st.randomMax), hi = Math.max(st.randomMin, st.randomMax);
        if (plan.isEmpty()) {
            ItemStack s = item();
            List<Catalog.Info> pool = new ArrayList<>();
            for (Catalog.Info i : Catalog.all()) if (Rules.fits(i, s) && Rules.blocked(i) == null) pool.add(i);
            for (int n = 0; n < 4 && !pool.isEmpty(); n++) {
                Catalog.Info i = pool.remove(R.nextInt(pool.size()));
                if (!Rules.r().allowIncompatible && plan.keySet().stream().map(Catalog::byId).anyMatch(o -> o != null && !Rules.compatible(o.holder(), i.holder()))) continue;
                plan.put(i.id(), 1);
            }
        }
        plan.replaceAll((k, v) -> Math.min(capOf(k), lo + R.nextInt(hi - lo + 1)));
        dirty = true;
    }

    private void refilter() {
        Store st = Store.get();
        shown.clear();
        ItemStack s = item();
        String q = st.search.trim().toLowerCase(Locale.ROOT);
        for (Catalog.Info i : Catalog.all()) {
            boolean ok = switch (st.category) {
                case "all" -> true;
                case "fits" -> Rules.fits(i, s) || plan.containsKey(i.id());
                case "planned" -> plan.containsKey(i.id());
                case "favorites" -> st.favorites.contains(i.id());
                case "recent" -> st.recent.contains(i.id());
                case "modded" -> !i.namespace().equals("minecraft");
                default -> i.category().equals(st.category);
            };
            if (ok && (q.isEmpty() || i.search().contains(q))) shown.add(i);
        }
        if (st.category.equals("recent")) shown.sort((a, b) -> st.recent.indexOf(a.id()) - st.recent.indexOf(b.id()));
    }

    private int rows() { return Math.max(1, (height - listY - 16) / 14); }

    private boolean clashes(String id) {
        Catalog.Info a = Catalog.byId(id);
        if (a == null) return false;
        for (String o : plan.keySet()) {
            if (o.equals(id)) continue;
            Catalog.Info b = Catalog.byId(o);
            if (b != null && !Rules.compatible(a.holder(), b.holder())) return true;
        }
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        Store st = Store.get();
        sync();
        refilter();
        ItemStack stack = item();

        // Categories
        int rh = 14, sideRows = Math.max(1, (height - 24 - 12) / rh);
        g.fill(4, 20, 8 + sideW, 22 + sideRows * rh, 0xC0101010);
        sideScroll = Math.max(0, Math.min(sideScroll, Math.max(0, cats.size() - sideRows)));
        for (int k = 0; k < sideRows && sideScroll + k < cats.size(); k++) {
            Cat c = cats.get(sideScroll + k);
            int y = 22 + k * rh;
            boolean sel = c.key().equals(st.category);
            if (sel) g.fill(6, y, 6 + sideW, y + rh, 0xC0406090);
            else if (mx >= 6 && mx < 6 + sideW && my >= y && my < y + rh) g.fill(6, y, 6 + sideW, y + rh, 0x30FFFFFF);
            g.text(font, fit(font, c.label(), sideW - 6), 9, y + 3, sel ? 0xFFFFFFFF : 0xFFD0D0D0, false);
            hots.add(new Hot(6, y, sideW, rh, 0, () -> { st.category = c.key(); scroll = 0; Store.save(); }));
        }

        // Enchantment list
        int rows = rows();
        g.fill(listX - 2, listY - 2, listX + listW + 2, listY + rows * 14 + 2, 0xC0101010);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, shown.size() - rows)));
        for (int k = 0; k < rows && scroll + k < shown.size(); k++) {
            Catalog.Info i = shown.get(scroll + k);
            int y = listY + k * 14;
            boolean fits = Rules.fits(i, stack);
            String why = Rules.blocked(i);
            if (i.id().equals(selected)) g.fill(listX, y, listX + listW, y + 14, 0xC0406090);
            else if (mx >= listX && mx < listX + listW && my >= y && my < y + 14) g.fill(listX, y, listX + listW, y + 14, 0x30FFFFFF);
            boolean fav = st.favorites.contains(i.id());
            int color = why != null ? 0xFF777777 : i.curse() ? 0xFFFF7070 : fits ? 0xFFE8E8E8 : 0xFF9A9A9A;
            Integer lv = plan.get(i.id());
            String lvText = lv == null ? "-" : roman(lv);
            int ctrlW = font.width("[-]") + font.width("[+]") + 40;
            boolean picked = fits && why == null && JPicks.isPicked(stack, i.id());
            if (fits && why == null && !i.curse()) {
                g.fill(listX + 3, y + 3, listX + 11, y + 11, 0xFF000000);
                if (picked) g.fill(listX + 4, y + 4, listX + 10, y + 10, 0xFF60E060);
                final String tid = i.id();
                hots.add(new Hot(listX, y, 14, 14, 0, () -> JPicks.toggle(item(), tid)));
            }
            g.text(font, (fav ? "\u2605 " : "") + fit(font, i.name(), listW - ctrlW - 28), listX + 15, y + 3, fav ? 0xFFFFD040 : color, false);
            int cx = listX + listW - ctrlW;
            final String id = i.id();
            link(g, "[-]", cx, y + 3, 0xFF80C0FF, () -> {
                Integer cur = plan.get(id);
                if (cur == null) return;
                int step = minecraft.hasShiftDown() ? 10 : 1;
                if (cur - step <= 0) plan.remove(id); else plan.put(id, cur - step);
                dirty = true;
            });
            g.centeredText(font, lvText, cx + font.width("[-]") + 20, y + 3, lv == null ? 0xFF666666 : clashes(id) ? 0xFFFF6060 : 0xFF80FF80);
            link(g, "[+]", cx + font.width("[-]") + 40, y + 3, 0xFF80C0FF, () -> {
                Integer cur = plan.get(id);
                int step = minecraft.hasShiftDown() ? 10 : 1;
                plan.put(id, Math.min(capOf(id), cur == null ? 1 : cur + step));
                dirty = true;
            });
            hots.add(new Hot(listX + 14, y, listW - ctrlW - 14, 14, 0, () -> selected = id));
            hots.add(new Hot(listX, y, listW - ctrlW, 14, 1, () -> {
                if (plan.containsKey(id)) plan.remove(id); else plan.put(id, Rules.maxFor(i));
                dirty = true;
            }));
            hots.add(new Hot(listX, y, listW - ctrlW, 14, 2, () -> { if (!st.favorites.remove(id)) st.favorites.add(id); Store.save(); }));
        }
        if (shown.isEmpty()) g.text(font, stack.isEmpty() ? "Hold an item, or pick All." : "Nothing here.", listX + 4, listY + 4, 0xFF888888, false);
        g.text(font, "Box: what J puts on this kind of item.  [-]/[+]: plan levels yourself, then Apply", listX, listY + rows * 14 + 4, 0xFF777777, false);

        // Panel
        g.fill(px - 2, 42, px + pw + 2, height - 4, 0xC0101010);
        g.item(stack, px + 2, 44);
        g.text(font, fit(font, stack.isEmpty() ? "Nothing in " + Slots.name(target) : stack.getHoverName().getString(), pw - 24), px + 22, 48,
                0xFFFFFFFF, false);
        int y = 62;
        List<Catalog.Info> jset = JPicks.chosen(stack, false);
        String head = stack.isEmpty() ? "" : "J gives it (" + (JPicks.custom(stack) ? "your picks" : "automatic") + "):";
        g.text(font, head, px + 3, y, 0xFFFFFFFF, false);
        if (JPicks.custom(stack)) link(g, "[reset]", px + pw - font.width("[reset]") - 3, y, 0xFFFF9070, () -> JPicks.reset(item()));
        y += 11;
        int maxLines = 4;
        StringBuilder line = new StringBuilder();
        List<String> jl = new ArrayList<>();
        for (Catalog.Info i : jset) {
            String part = i.name() + " " + roman(Rules.maxFor(i));
            if (font.width(line + ", " + part) > pw - 6 && line.length() > 0) { jl.add(line.toString()); line = new StringBuilder(); }
            line.append(line.length() > 0 ? ", " : "").append(part);
        }
        if (line.length() > 0) jl.add(line.toString());
        for (int k = 0; k < Math.min(maxLines, jl.size()); k++) g.text(font, jl.get(k), px + 3, y + k * 10, 0xFFB0A0FF, false);
        if (jl.size() > maxLines) g.text(font, "...", px + pw - 12, y + (maxLines - 1) * 10, 0xFF888888, false);
        if (jset.isEmpty() && !stack.isEmpty()) g.text(font, "Nothing ticked: J won't change it", px + 3, y, 0xFF888888, false);
        if (dirty) g.text(font, "Plan changed: " + plan.size() + " (press Apply)", px + 3, 108, 0xFFFFC060, false);
        y = 118;
        Catalog.Info sel = selected == null ? null : Catalog.byId(selected);
        if (sel != null) {
            String why = Rules.blocked(sel);
            g.text(font, fit(font, sel.name() + "  (normal max " + sel.normalMax() + ", allowed " + Rules.maxFor(sel) + ")", pw - 6), px + 3, y, 0xFFFFFFFF, false);
            List<FormattedCharSequence> lines = font.split(FormattedText.of(why != null ? "Can't add: " + why + "." : sel.description()), pw - 6);
            for (int k = 0; k < Math.min(2, lines.size()); k++) g.text(font, lines.get(k), px + 3, y + 10 + k * 9, why != null ? 0xFFFF8080 : 0xFFAAAAAA, false);
        } else {
            g.text(font, "Click an enchantment to see what it does.", px + 3, y, 0xFF888888, false);
        }
        int by = 162 + 20 + 20 + 22;
        g.text(font, "Random", px, by + 4, 0xFFAAAAAA, false);
        g.text(font, "to", px + 72, by + 4, 0xFFAAAAAA, false);
        g.text(font, "Multiply \u00d7", px + pw - 80, by + 4, 0xFFAAAAAA, false);
        drawToast(g, listX + listW / 2, listY + rows * 14 - 14);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) {
            if (mx < listX - 2) sideScroll -= (int) Math.signum(sy) * 2;
            else if (mx < px) scroll -= (int) Math.signum(sy) * 3;
            else return super.mouseScrolled(mx, my, sx, sy);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event, doubleClick);
    }
}
