package net.anas.maxenchantmod.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.anas.maxenchantmod.Slots;
import net.anas.maxenchantmod.network.EnchantPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Saved enchantment sets. Apply one to the item, your armor, your hotbar or your whole inventory. */
public class PresetsScreen extends Base {
    private static int sel, listScroll, rowScroll;
    private Button deleteButton;
    private long deleteArmed;
    private int listW = 130, rx, rw, rowsY;

    public PresetsScreen() { super("Max Enchant: Presets", 1); }

    private Store.Preset cur() {
        List<Store.Preset> l = Store.get().presets;
        if (l.isEmpty()) return null;
        sel = Math.max(0, Math.min(sel, l.size() - 1));
        return l.get(sel);
    }

    @Override
    protected void init() {
        Store st = Store.get();
        addNav();
        rx = 6 + listW + 10;
        rw = width - rx - 8;
        int bottom = height - 24;
        button("New from plan", 6, bottom - 40, listW, "A new preset from what's planned on the Enchant page", () -> {
            if (EnchantScreen.plan.isEmpty()) { toast("Plan something on the Enchant page first"); return; }
            Store.Preset p = new Store.Preset();
            p.name = "My Preset " + (st.presets.size() + 1);
            p.enchants.putAll(EnchantScreen.plan);
            add(p);
        });
        button("New empty", 6, bottom - 20, listW, null, () -> add(new Store.Preset("New Preset " + (st.presets.size() + 1), "")));
        button("Import", 6, bottom, listW, "Load preset files from " + Store.presetFolder(), this::importPresets);

        Store.Preset p = cur();
        EditBox name = new EditBox(font, rx, 22, rw, 18, Component.literal("Name"));
        name.setMaxLength(48);
        name.setValue(p == null ? "" : p.name);
        name.setResponder(s -> { Store.Preset q = cur(); if (q != null && !s.isBlank()) q.name = s.trim(); });
        addRenderableWidget(name);

        int n = 5, bw = (rw - 4 * 3) / n, y = 44;
        button("This item", rx, y, bw, "Add the preset to the item picked on the Enchant page", () -> applyTo(new int[]{EnchantScreen.target}));
        button("All armor", rx + (bw + 3), y, bw, "Add it to each armor piece you're wearing (only what fits each one)",
                () -> applyTo(new int[]{Slots.HEAD, Slots.CHEST, Slots.LEGS, Slots.FEET}));
        button("Hands+armor", rx + 2 * (bw + 3), y, bw, "Main hand, off hand and armor",
                () -> applyTo(new int[]{Slots.MAIN_HAND, Slots.OFF_HAND, Slots.HEAD, Slots.CHEST, Slots.LEGS, Slots.FEET}));
        button("Hotbar", rx + 3 * (bw + 3), y, bw, "Every item in your hotbar it fits", () -> applyTo(range(0, 9)));
        button("Inventory", rx + 4 * (bw + 3), y, rw - 4 * (bw + 3), "Every item in your inventory it fits", () -> applyTo(range(0, 36)));
        y += 20;
        button("Add plan", rx, y, bw, "Add what's planned on the Enchant page to this preset", () -> {
            Store.Preset q = cur();
            if (q != null) { q.enchants.putAll(EnchantScreen.plan); Store.save(); }
        });
        button("Load to plan", rx + (bw + 3), y, bw, "Put this preset in the Enchant page's plan to fine-tune it", () -> {
            Store.Preset q = cur();
            if (q == null) return;
            EnchantScreen.plan.putAll(resolve(q.enchants, EnchantScreen.item(), true));
            EnchantScreen.dirty = true;
            minecraft.gui.setScreen(new EnchantScreen());
        });
        button("Duplicate", rx + 2 * (bw + 3), y, bw, null, () -> { Store.Preset q = cur(); if (q != null) add(q.copy(q.name + " copy")); });
        button("Export", rx + 3 * (bw + 3), y, bw, "Save as a file you can share", this::export);
        deleteButton = button("Delete", rx + 4 * (bw + 3), y, rw - 4 * (bw + 3), null, () -> {
            Store.Preset q = cur();
            if (q == null) return;
            if (System.currentTimeMillis() < deleteArmed) {
                st.presets.remove(q);
                Store.save();
                rebuildWidgets();
            } else {
                deleteArmed = System.currentTimeMillis() + 3000;
                deleteButton.setMessage(Component.literal("Sure?").withStyle(ChatFormatting.RED));
            }
        });
        rowsY = y + 24;
    }

    private static int[] range(int a, int b) {
        int[] r = new int[b - a];
        for (int i = a; i < b; i++) r[i - a] = i;
        return r;
    }

    private void add(Store.Preset p) {
        Store.get().presets.add(p);
        sel = Store.get().presets.size() - 1;
        Store.save();
        rebuildWidgets();
    }

    /** Turns "max" (-1) into real levels and, unless fitting is off, keeps only what fits the item. */
    static Map<String, Integer> resolve(Map<String, Integer> enchants, ItemStack stack, boolean keepAll) {
        Map<String, Integer> out = new LinkedHashMap<>();
        enchants.forEach((id, lv) -> {
            Catalog.Info i = Catalog.byId(id);
            if (i == null || Rules.blocked(i) != null) return;
            if (!keepAll && !Rules.fits(i, stack)) return;
            if (!Rules.r().allowIncompatible && out.keySet().stream().map(Catalog::byId)
                    .anyMatch(o -> o != null && !Rules.compatible(o.holder(), i.holder()))) return;
            out.put(id, lv < 0 ? Rules.maxFor(i) : Math.min(lv, Rules.capFor(i)));
        });
        return out;
    }

    private void applyTo(int[] slots) {
        Store.Preset p = cur();
        if (p == null || minecraft.player == null) return;
        List<EnchantPayload.Target> targets = new ArrayList<>();
        for (int s : slots) {
            ItemStack stack = Slots.get(minecraft.player, s);
            if (stack.isEmpty()) continue;
            Map<String, Integer> e = resolve(p.enchants, stack, false);
            if (!e.isEmpty()) targets.add(EnchantScreen.targetFor(s, e, false));
        }
        if (targets.isEmpty()) { toast("Nothing there that this preset fits"); return; }
        for (int i = 0; i < targets.size(); i += 64) EnchantScreen.send(targets.subList(i, Math.min(targets.size(), i + 64)));
        toast("Applied " + p.name + " to " + targets.size() + (targets.size() == 1 ? " item" : " items"));
        EnchantScreen.revert();
    }

    private void export() {
        Store.Preset p = cur();
        if (p == null) return;
        try {
            Files.createDirectories(Store.presetFolder());
            String f = p.name.replaceAll("[^A-Za-z0-9 _-]", "_").trim() + ".json";
            Files.writeString(Store.presetFolder().resolve(f), Store.gson().toJson(p), StandardCharsets.UTF_8);
            toast("Exported to config/maxenchant/presets/" + f);
        } catch (Exception e) {
            toast("Export failed: " + e.getMessage());
        }
    }

    private void importPresets() {
        int added = 0, skipped = 0;
        try {
            Files.createDirectories(Store.presetFolder());
            List<Path> files;
            try (Stream<Path> s = Files.list(Store.presetFolder())) { files = s.filter(f -> f.toString().endsWith(".json")).sorted().toList(); }
            for (Path f : files) {
                JsonElement root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
                List<JsonElement> items = new ArrayList<>();
                if (root.isJsonArray()) root.getAsJsonArray().forEach(items::add); else items.add(root);
                for (JsonElement e : items) {
                    Store.Preset p = Store.gson().fromJson(e, Store.Preset.class);
                    if (p == null || p.name == null || p.enchants == null) continue;
                    if (Store.get().presets.stream().anyMatch(x -> x.name.equalsIgnoreCase(p.name))) { skipped++; continue; }
                    if (p.description == null) p.description = "";
                    Store.get().presets.add(p);
                    added++;
                }
            }
        } catch (Exception e) {
            toast("Import failed: " + e.getMessage());
            return;
        }
        Store.save();
        rebuildWidgets();
        toast(added == 0 && skipped == 0 ? "No preset files in config/maxenchant/presets" : "Imported " + added + (skipped > 0 ? " (" + skipped + " already here)" : ""));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        if (deleteButton != null && System.currentTimeMillis() >= deleteArmed) deleteButton.setMessage(Component.literal("Delete"));
        List<Store.Preset> l = Store.get().presets;
        int lr = Math.max(1, (height - 22 - 70) / 16);
        g.fill(4, 20, 8 + listW, 22 + lr * 16, 0xC0101010);
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, l.size() - lr)));
        for (int k = 0; k < lr && listScroll + k < l.size(); k++) {
            int idx = listScroll + k;
            int y = 22 + k * 16;
            if (idx == sel) g.fill(6, y, 6 + listW, y + 16, 0xC0406090);
            else if (mx >= 6 && mx < 6 + listW && my >= y && my < y + 16) g.fill(6, y, 6 + listW, y + 16, 0x30FFFFFF);
            g.text(font, fit(font, l.get(idx).name, listW - 6), 9, y + 4, idx == sel ? 0xFFFFFFFF : 0xFFD0D0D0, false);
            hots.add(new Hot(6, y, listW, 16, 0, () -> { sel = idx; rowScroll = 0; rebuildWidgets(); }));
        }
        Store.Preset p = cur();
        int rows = Math.max(1, (height - rowsY - 30) / 13);
        g.fill(rx - 2, rowsY - 2, rx + rw + 2, rowsY + rows * 13 + 2, 0xC0101010);
        if (p != null) {
            List<String> ids = new ArrayList<>(p.enchants.keySet());
            rowScroll = Math.max(0, Math.min(rowScroll, Math.max(0, ids.size() - rows)));
            for (int k = 0; k < rows && rowScroll + k < ids.size(); k++) {
                String id = ids.get(rowScroll + k);
                int y = rowsY + k * 13;
                int lv = p.enchants.get(id);
                g.text(font, fit(font, Catalog.name(id), rw / 2), rx + 3, y + 2, 0xFFE0E0E0, false);
                int bx = rx + rw / 2 + 10;
                link(g, "[-]", bx, y + 2, 0xFF80C0FF, () -> { p.enchants.put(id, lv < 0 ? 10 : Math.max(1, lv - (minecraft.hasShiftDown() ? 10 : 1))); Store.save(); });
                g.centeredText(font, lv < 0 ? "Max" : roman(lv), bx + 34, y + 2, 0xFF80FF80);
                link(g, "[+]", bx + 52, y + 2, 0xFF80C0FF, () -> { p.enchants.put(id, lv < 0 ? -1 : lv >= 255 ? -1 : Math.min(255, lv + (minecraft.hasShiftDown() ? 10 : 1))); Store.save(); });
                link(g, "[Max]", bx + 76, y + 2, 0xFF80C0FF, () -> { p.enchants.put(id, -1); Store.save(); });
                link(g, "[x]", rx + rw - 16, y + 2, 0xFFFF7070, () -> { p.enchants.remove(id); Store.save(); });
            }
            if (ids.isEmpty()) g.text(font, "Empty. Plan enchantments on the Enchant page, then press \"Add plan\".", rx + 4, rowsY + 4, 0xFF888888, false);
            g.text(font, fit(font, (p.description.isEmpty() ? "" : p.description + ".  ") + "Max = the highest level allowed. Only enchantments that fit each item are added.",
                    rw), rx, height - 22, 0xFF888888, false);
        }
        drawToast(g, rx + rw / 2, height - 36);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) {
            if (mx < rx) listScroll -= (int) Math.signum(sy); else rowScroll -= (int) Math.signum(sy);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
