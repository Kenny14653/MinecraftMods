package net.anas.maxlevel.client;

import net.anas.maxlevel.EditPayload;
import net.anas.maxlevel.LevelRules;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Settings for Max Level: global max, per-enchantment limits, safety caps, anvil options, per-world rules, presets. */
public class MaxLevelScreen extends Screen {
    private record Ench(String id, String name, int normal) {}
    private record Hot(int x, int y, int w, int h, Runnable action) {
        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private static LevelRules draft;
    private static boolean worldOnly;
    private static String filter = "";
    private static int scroll;
    private final List<Ench> all = new ArrayList<>();
    private final List<Hot> hots = new ArrayList<>();
    private final List<AbstractWidget> editors = new ArrayList<>();
    private String toast;
    private long toastEnd;
    private int x0, w, listY, rows;
    private static String presetName = "my-levels";
    private static int importIndex;

    public MaxLevelScreen() {
        super(Component.literal("Max Level"));
        if (MaxLevelClient.installedOnServer()) ClientPlayNetworking.send(new EditPayload("", false));
    }

    void received() {
        draft = null;
        rebuildWidgets();
    }

    private boolean canEdit() { return MaxLevelClient.last != null && MaxLevelClient.last.canEdit(); }

    @Override
    protected void init() {
        editors.clear();
        all.clear();
        if (minecraft.level != null) {
            minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(h ->
                    all.add(new Ench(h.key().identifier().toString(), h.value().description().getString(), h.value().definition().maxLevel())));
            all.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        }
        if (draft == null) {
            draft = MaxLevelClient.last != null ? LevelRules.fromJson(MaxLevelClient.last.json()) : LevelRules.active.copy();
            worldOnly = MaxLevelClient.last != null && MaxLevelClient.last.worldOwn();
        }
        w = Math.min(520, width - 12);
        x0 = (width - w) / 2;
        int y = 22, gap = 3;
        int bw = (w - 8 * gap) / 9;
        edit(button(draft.enabled ? "Levels: ON" : "Levels: vanilla", x0, y, bw * 2, "Off = Minecraft's normal levels everywhere",
                () -> { draft.enabled = !draft.enabled; rebuildWidgets(); }));
        EditBox max = new EditBox(font, x0 + bw * 2 + gap + 44, y, bw - 4 + 10, 18, Component.literal("Max"));
        max.setMaxLength(3);
        max.setValue(String.valueOf(draft.globalMax));
        max.setTooltip(Tooltip.create(Component.literal("Max level for every enchantment without its own setting (1 to 255)")));
        max.setResponder(s -> { try { draft.globalMax = Math.max(1, Math.min(255, Integer.parseInt(s.trim()))); } catch (Exception ignored) { } });
        edit(addRenderableWidget(max));
        int px = x0 + bw * 3 + 2 * gap + 50;
        int pw = (x0 + w - px - 4 * gap) / 5;
        String[] presets = {"Vanilla", "10", "50", "100", "255"};
        for (int k = 0; k < presets.length; k++) {
            String p = presets[k];
            edit(button(p, px + k * (pw + gap), y, pw, p.equals("Vanilla") ? "Use Minecraft's normal levels" : "Every enchantment up to " + p, () -> {
                if (p.equals("Vanilla")) draft.enabled = false;
                else { draft.enabled = true; draft.globalMax = Integer.parseInt(p); }
                rebuildWidgets();
            }));
        }
        y += 22;
        int third = (w - 2 * gap) / 3;
        edit(button("Safety caps: " + (draft.safetyCaps ? "On" : "Off"), x0, y, third,
                "Keeps Lure and Quick Charge at 5. Higher Lure stops fish biting and higher Quick Charge breaks crossbows",
                () -> { draft.safetyCaps = !draft.safetyCaps; rebuildWidgets(); }));
        edit(button("Mix incompatible: " + (draft.allowIncompatible ? "On" : "Off"), x0 + third + gap, y, third,
                "Anvils let enchantments that normally clash go together, like Sharpness + Smite or Protection + Blast Protection",
                () -> { draft.allowIncompatible = !draft.allowIncompatible; rebuildWidgets(); }));
        edit(button("Any item: " + (draft.anyItem ? "On" : "Off"), x0 + 2 * (third + gap), y, w - 2 * (third + gap),
                "Anvils accept any enchantment on any item, like Sharpness on a pickaxe",
                () -> { draft.anyItem = !draft.anyItem; rebuildWidgets(); }));
        y += 22;
        int q = (w - 5 * gap) / 6;
        boolean sp = MaxLevelClient.last != null && MaxLevelClient.last.singleplayer();
        edit(button(worldOnly ? "Save for: this world" : "Save for: all worlds", x0, y, q * 2,
                sp ? "Use these rules in every world, or only in this one" : "Use these rules on this server only, or as the server's default",
                () -> { worldOnly = !worldOnly; rebuildWidgets(); }));
        Button save = button("Save", x0 + 2 * q + gap, y, q, "Save and apply right away", () -> {
            ClientPlayNetworking.send(new EditPayload(draft.toJson(), worldOnly));
            toast("Saved");
        });
        save.active = canEdit();
        edit(button("1.0 defaults", x0 + 3 * q + 2 * gap, y, q, "Everything to 255 except Silk Touch, Mending, Infinity, Channeling and curses",
                () -> { draft = LevelRules.defaults(); rebuildWidgets(); }));
        EditBox name = new EditBox(font, x0 + 4 * q + 3 * gap, y, q, 18, Component.literal("Preset name"));
        name.setValue(presetName);
        name.setResponder(s -> presetName = s);
        name.setTooltip(Tooltip.create(Component.literal("Name for Export")));
        addRenderableWidget(name);
        int last = w - 5 * q - 5 * gap;
        button("Export", x0 + 5 * q + 4 * gap, y, last / 2, "Save these settings as a preset file you can share", this::export);
        edit(button("Import", x0 + 5 * q + 5 * gap + last / 2, y, last - last / 2, "Load the next preset file from config/maxlevel/presets", this::importNext));
        y += 24;
        EditBox search = new EditBox(font, x0, y, w, 16, Component.literal("Search"));
        search.setHint(Component.literal("Search enchantments...").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(filter);
        search.setResponder(s -> { filter = s; scroll = 0; });
        addRenderableWidget(search);
        listY = y + 20;
        rows = Math.max(1, (height - listY - 26) / 13);
        for (AbstractWidget e : editors) e.active = canEdit() || !MaxLevelClient.installedOnServer();
        if (!canEdit()) save.active = false;
    }

    private void edit(AbstractWidget w) { editors.add(w); }

    private Button button(String label, int x, int y, int bw, String tip, Runnable r) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> r.run()).bounds(x, y, bw, 18)
                .tooltip(Tooltip.create(Component.literal(tip))).build());
    }

    private void toast(String s) { toast = s; toastEnd = System.currentTimeMillis() + 3000; }

    private void export() {
        try {
            String file = presetName.replaceAll("[^A-Za-z0-9 _-]", "_").trim();
            if (file.isEmpty()) file = "preset";
            Path p = LevelRules.presetFolder().resolve(file + ".json");
            draft.write(p);
            toast("Exported to config/maxlevel/presets/" + file + ".json");
        } catch (Exception e) {
            toast("Export failed: " + e.getMessage());
        }
    }

    private void importNext() {
        try {
            Files.createDirectories(LevelRules.presetFolder());
            List<Path> files;
            try (Stream<Path> s = Files.list(LevelRules.presetFolder())) { files = s.filter(f -> f.toString().endsWith(".json")).sorted().toList(); }
            if (files.isEmpty()) { toast("No preset files in config/maxlevel/presets"); return; }
            Path f = files.get(Math.floorMod(importIndex++, files.size()));
            LevelRules r = LevelRules.read(f);
            if (r == null) { toast("Couldn't read " + f.getFileName()); return; }
            draft = r;
            presetName = f.getFileName().toString().replace(".json", "");
            rebuildWidgets();
            toast("Loaded " + f.getFileName() + ". Press Save to use it.");
        } catch (Exception e) {
            toast("Import failed: " + e.getMessage());
        }
    }

    private List<Ench> shown() {
        String f = filter.trim().toLowerCase(Locale.ROOT);
        List<Ench> out = new ArrayList<>();
        for (Ench e : all) if (f.isEmpty() || e.name().toLowerCase(Locale.ROOT).contains(f) || e.id().contains(f)) out.add(e);
        return out;
    }

    private void link(GuiGraphicsExtractor g, String s, int x, int y, int color, Runnable r) {
        g.text(font, s, x, y, color, false);
        if (canEdit() || !MaxLevelClient.installedOnServer()) hots.add(new Hot(x - 1, y - 2, font.width(s) + 2, 12, r));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        hots.clear();
        super.extractRenderState(g, mx, my, partial);
        g.text(font, title, 6, 6, 0xFFFFFFFF, false);
        int bw = (w - 8 * 3) / 9;
        g.text(font, "Max:", x0 + bw * 2 + 3 + 18, 27, 0xFFAAAAAA, false);
        g.fill(x0 - 2, listY - 2, x0 + w + 2, listY + rows * 13 + 2, 0xC0101010);
        int cName = x0 + 4, cNormal = x0 + w / 2 - 20, cNow = cNormal + 50, cSet = cNow + 50;
        g.text(font, "Enchantment", cName, listY - 12 + 0, 0xFF777777, false);
        List<Ench> list = shown();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - rows)));
        for (int k = 0; k < rows && scroll + k < list.size(); k++) {
            Ench e = list.get(scroll + k);
            int y = listY + k * 13;
            if (mx >= x0 && mx < x0 + w && my >= y && my < y + 13) g.fill(x0, y, x0 + w, y + 13, 0x30FFFFFF);
            int now = draft.maxFor(e.id(), e.normal());
            g.text(font, e.name(), cName, y + 2, 0xFFE0E0E0, false);
            g.text(font, "normal " + e.normal(), cNormal, y + 2, 0xFF888888, false);
            g.text(font, "now " + now, cNow, y + 2, now > e.normal() ? 0xFF80FF80 : now < e.normal() ? 0xFFFF9070 : 0xFFAAAAAA, false);
            Integer own = draft.perEnchant.get(e.id());
            String mode = own == null ? "[Global]" : own == 0 ? "[Normal]" : "[Custom]";
            link(g, mode, cSet, y + 2, 0xFF80C0FF, () -> {
                if (own == null) draft.perEnchant.put(e.id(), 0);
                else if (own == 0) draft.perEnchant.put(e.id(), Math.max(e.normal(), Math.min(255, draft.globalMax)));
                else draft.perEnchant.remove(e.id());
            });
            if (own != null && own > 0) {
                int sx = cSet + font.width("[Custom]") + 8;
                link(g, "[-]", sx, y + 2, 0xFF80C0FF, () -> draft.perEnchant.put(e.id(), Math.max(1, own - (minecraft.hasShiftDown() ? 10 : 1))));
                g.text(font, String.valueOf(own), sx + 20, y + 2, 0xFFFFFFFF, false);
                link(g, "[+]", sx + 42, y + 2, 0xFF80C0FF, () -> draft.perEnchant.put(e.id(), Math.min(255, own + (minecraft.hasShiftDown() ? 10 : 1))));
            }
        }
        String status;
        if (!MaxLevelClient.installedOnServer()) status = "This server doesn't have Max Level 2.0, so changes here can't be saved.";
        else if (MaxLevelClient.last == null) status = "Loading the rules...";
        else if (!canEdit()) status = "Only operators can change these rules. You're seeing the server's rules.";
        else status = "Global = use the max above.  Normal = Minecraft's own max.  Custom = its own max (Shift: 10 at a time).";
        g.text(font, status, x0, height - 22, 0xFF999999, false);
        StringBuilder others = new StringBuilder();
        FabricLoader.getInstance().getAllMods().forEach(m -> {
            String id = m.getMetadata().getId();
            if (!id.equals("max-level") && (id.contains("enchant") || id.contains("level")) && !id.startsWith("fabric")) {
                others.append(others.length() > 0 ? ", " : "").append(m.getMetadata().getName());
            }
        });
        if (others.length() > 0) g.text(font, "Other enchanting mods installed: " + others + ". If levels look odd, one may be changing them too.",
                x0, height - 11, 0xFFFFC060, false);
        if (toast != null && System.currentTimeMillis() < toastEnd) {
            int tw = font.width(toast);
            g.fill(width / 2 - tw / 2 - 4, height - 39, width / 2 + tw / 2 + 4, height - 25, 0xD0000000);
            g.centeredText(font, toast, width / 2, height - 36, 0xFF80FF80);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        for (Hot h : new ArrayList<>(hots)) if (h.hit(event.x(), event.y())) { h.action().run(); return true; }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) { scroll -= (int) Math.signum(sy) * 3; if (scroll < 0) scroll = 0; return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void onClose() {
        draft = null;
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
