package dev.effectmenu.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Presets (and, in tools mode, the special tools): named effect groups you apply in one click. */
public class PresetsScreen extends BaseScreen {
    private static final int[] DURATION_STEPS = {10, 30, 60, 180, 300, 600, 1800, 3600, -1};
    private static int selPresets, selTools;
    private final boolean tools;
    private EditBox nameBox;
    private Button deleteButton;
    private long deleteArmed;
    private int listW = 120, rx, rw, rowsY, listScroll, effScroll;

    public PresetsScreen(boolean tools) {
        super(tools ? "Effect Menu: Edit tools" : "Effect Menu: Presets", tools ? 3 : 2);
        this.tools = tools;
    }

    public static PresetsScreen editTool(int index) {
        selTools = index;
        return new PresetsScreen(true);
    }

    private List<Preset> list() { return tools ? Config.get().tools : Config.get().presets; }

    private int sel() { return tools ? selTools : selPresets; }

    private void setSel(int i) { if (tools) selTools = i; else selPresets = i; }

    private Preset cur() {
        List<Preset> l = list();
        if (l.isEmpty()) return null;
        setSel(Math.max(0, Math.min(sel(), l.size() - 1)));
        return l.get(sel());
    }

    @Override
    protected void init() {
        addNav();
        Config c = Config.get();
        rx = 6 + listW + 10;
        rw = width - rx - 8;
        int bottom = height - 22;
        if (tools) {
            button("Back to tools", 6, bottom, listW, () -> minecraft.gui.setScreen(new ToolsScreen()));
            button("Reset tools", 6, bottom - 20, listW, "Put every tool back to how it came", () -> {
                c.tools.clear();
                c.tools.addAll(Defaults.tools());
                Config.save();
                rebuildWidgets();
            });
        } else {
            button("New empty", 6, bottom - 40, listW, () -> add(new Preset("New Preset " + (c.presets.size() + 1), "")));
            button("New from active", 6, bottom - 20, listW, "Make a preset from the effects you have now", () -> {
                Preset p = new Preset("Active " + (c.presets.size() + 1), "");
                Actions.active().forEach((id, i) -> p.effects.add(Actions.specOf(id, i)));
                if (!p.effects.isEmpty()) p.icon = p.effects.get(0).id;
                add(p);
            });
            button("Import", 6, bottom, listW, "Load preset files from " + Config.presetFolder(), this::importPresets);
        }

        Preset p = cur();
        nameBox = new EditBox(font, rx, 22, rw, 18, Component.literal("Name"));
        nameBox.setMaxLength(48);
        nameBox.setValue(p == null ? "" : p.name);
        nameBox.setTooltip(Tooltip.create(Component.literal("Type to rename")));
        nameBox.setResponder(s -> { Preset q = cur(); if (q != null && !s.isBlank()) q.name = s.trim(); });
        nameBox.active = p != null && !(tools && p.name.equals(Actions.CHAOS));
        addRenderableWidget(nameBox);

        int n = tools ? 3 : 6;
        int bw = (rw - (n - 1) * 3) / n;
        int y = 44, x = rx;
        Button apply = button("Apply", x, y, bw, () -> { Preset q = cur(); if (q != null) Actions.applyPreset(q); });
        x += bw + 3;
        Button addTicked = button("Add ticked", x, y, bw, "Add the effects ticked on the Effects page", () -> {
            Preset q = cur();
            if (q == null) return;
            if (EffectsScreen.selection.isEmpty()) { toast("Tick effects on the Effects page first"); return; }
            for (Spec s : EffectsScreen.selection.values()) { q.effects.removeIf(e -> e.id.equals(s.id)); q.effects.add(s.copy()); }
            if (q.icon.isEmpty()) q.icon = q.effects.get(0).id;
            Config.save();
        });
        x += bw + 3;
        Button addActive = button("Add active", x, y, tools ? rx + rw - x : bw, "Add the effects you have now", () -> {
            Preset q = cur();
            if (q == null) return;
            Map<String, MobEffectInstance> a = Actions.active();
            a.forEach((id, i) -> { q.effects.removeIf(e -> e.id.equals(id)); Spec s = Actions.specOf(id, i); if (tools) s.seconds = -1; q.effects.add(s); });
            Config.save();
        });
        if (!tools) {
            x += bw + 3;
            button("Duplicate", x, y, bw, () -> { Preset q = cur(); if (q != null) add(q.copy(q.name + " copy")); });
            x += bw + 3;
            button("Export", x, y, bw, "Save as a file you can share", this::exportPreset);
            x += bw + 3;
            deleteButton = button("Delete", x, y, rx + rw - x, () -> {
                Preset q = cur();
                if (q == null) return;
                if (System.currentTimeMillis() < deleteArmed) {
                    c.presets.remove(q);
                    Config.save();
                    rebuildWidgets();
                    toast("Deleted " + q.name);
                } else {
                    deleteArmed = System.currentTimeMillis() + 3000;
                    deleteButton.setMessage(Component.literal("Sure?").withStyle(ChatFormatting.RED));
                }
            });
        }
        boolean has = p != null, chaos = has && tools && p.name.equals(Actions.CHAOS);
        apply.active = has;
        addTicked.active = has && !chaos;
        addActive.active = has && !chaos;
        rowsY = 66;
    }

    private void add(Preset p) {
        list().add(p);
        setSel(list().size() - 1);
        Config.save();
        rebuildWidgets();
    }

    private void exportPreset() {
        Preset p = cur();
        if (p == null) return;
        try {
            Files.createDirectories(Config.presetFolder());
            String file = p.name.replaceAll("[^A-Za-z0-9 _-]", "_").trim() + ".json";
            Files.writeString(Config.presetFolder().resolve(file), Config.gson().toJson(p), StandardCharsets.UTF_8);
            toast("Exported to config/effectmenu/presets/" + file);
        } catch (Exception e) {
            toast("Export failed: " + e.getMessage());
        }
    }

    private void importPresets() {
        int added = 0, skipped = 0;
        try {
            Files.createDirectories(Config.presetFolder());
            List<Path> files;
            try (Stream<Path> s = Files.list(Config.presetFolder())) { files = s.filter(f -> f.toString().endsWith(".json")).sorted().toList(); }
            for (Path f : files) {
                JsonElement root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
                List<JsonElement> items = new ArrayList<>();
                if (root.isJsonArray()) root.getAsJsonArray().forEach(items::add); else items.add(root);
                for (JsonElement e : items) {
                    Preset p = Config.gson().fromJson(e, Preset.class);
                    if (p == null || p.name == null || p.effects == null) continue;
                    if (Config.get().presets.stream().anyMatch(x -> x.name.equalsIgnoreCase(p.name))) { skipped++; continue; }
                    if (p.icon == null) p.icon = "";
                    if (p.description == null) p.description = "";
                    Config.get().presets.add(p);
                    added++;
                }
            }
        } catch (Exception e) {
            toast("Import failed: " + e.getMessage());
            return;
        }
        Config.save();
        rebuildWidgets();
        toast(added == 0 && skipped == 0 ? "No preset files in config/effectmenu/presets"
                : "Imported " + added + (skipped > 0 ? " (" + skipped + " already here)" : ""));
    }

    private int listRows() { return Math.max(1, (height - 22 - (tools ? 46 : 66)) / 18); }

    private int effRows() { return Math.max(1, (height - rowsY - 30) / 16); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        if (deleteButton != null && System.currentTimeMillis() >= deleteArmed) deleteButton.setMessage(Component.literal("Delete"));
        List<Preset> l = list();
        int lr = listRows();
        panel(g, 4, 20, 8 + listW, 22 + lr * 18);
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, l.size() - lr)));
        for (int k = 0; k < lr && listScroll + k < l.size(); k++) {
            int idx = listScroll + k;
            Preset p = l.get(idx);
            int y = 22 + k * 18;
            if (idx == sel()) g.fill(6, y, 6 + listW, y + 18, Theme.accent());
            else if (mx >= 6 && mx < 6 + listW && my >= y && my < y + 18) g.fill(6, y, 6 + listW, y + 18, Theme.hover());
            if (!p.iconId().isEmpty()) icon(g, p.iconId(), 8, y + 1, 16);
            g.text(font, fit(font, p.name, listW - 24), 27, y + 5, idx == sel() ? 0xFFFFFFFF : Theme.text(), false);
            hots.add(new Hot(6, y, listW, 18, 0, () -> { setSel(idx); effScroll = 0; rebuildWidgets(); }));
        }
        if (l.isEmpty()) g.text(font, "No presets yet", 10, 28, Theme.dim(), false);

        Preset p = cur();
        int er = effRows();
        panel(g, rx - 2, rowsY - 2, rx + rw + 2, rowsY + er * 16 + 2);
        if (p != null) {
            if (tools && p.name.equals(Actions.CHAOS)) {
                g.textWithWordWrap(font, net.minecraft.network.chat.FormattedText.of(
                        "Random Chaos picks 3 random good and 2 random bad effects each time you turn it on. Effects listed on the Random page's "
                                + "\"Never pick\" list are skipped, and its level and time settings are used."), rx + 4, rowsY + 4, rw - 8, Theme.text(), false);
            } else {
                effScroll = Math.max(0, Math.min(effScroll, Math.max(0, p.effects.size() - er)));
                for (int k = 0; k < er && effScroll + k < p.effects.size(); k++) {
                    Spec s = p.effects.get(effScroll + k);
                    int y = rowsY + k * 16;
                    if (s.id.equals(p.iconId())) g.fill(rx, y, rx + rw, y + 16, 0x30FFD040);
                    icon(g, s.id, rx + 2, y + 1, 14);
                    g.text(font, fit(font, Catalog.name(s.id), rw / 2 - 20), rx + 20, y + 4, Theme.text(), false);
                    int bx = rx + rw / 2;
                    link(g, "[-]", bx, y + 4, Theme.link(), () -> { s.level = Math.max(1, s.level - 1); Config.save(); });
                    g.text(font, Spec.roman(s.level), bx + 18, y + 4, 0xFFFFFFFF, false);
                    link(g, "[+]", bx + 44, y + 4, Theme.link(), () -> { s.level = Math.min(255, s.level + 1); Config.save(); });
                    link(g, Spec.durationText(s.seconds), bx + 66, y + 4, 0xFF60E0FF, () -> { s.seconds = nextDuration(s.seconds); Config.save(); });
                    link(g, "[x]", rx + rw - 16, y + 4, 0xFFFF7070, () -> { p.effects.remove(s); Config.save(); });
                    final int fk = effScroll + k;
                    hots.add(new Hot(rx, y, rw / 2, 16, 2, () -> { p.icon = p.effects.get(fk).id; Config.save(); }));
                }
                if (p.effects.isEmpty()) g.text(font, "Empty. Use \"Add ticked\" or \"Add active\".", rx + 4, rowsY + 4, Theme.dim(), false);
            }
            String help = tools && p.name.equals(Actions.CHAOS) ? "" : "Click the time to change it.  Middle-click a row to make it the icon.";
            g.text(font, fit(font, (p.description.isEmpty() ? "" : p.description + "  ") + help, rw), rx, height - 14, Theme.dim(), false);
        }
        drawToast(g, rx + rw / 2, height - 28);
    }

    private static int nextDuration(int cur) {
        for (int k = 0; k < DURATION_STEPS.length; k++) if (DURATION_STEPS[k] == cur) return DURATION_STEPS[(k + 1) % DURATION_STEPS.length];
        for (int d : DURATION_STEPS) if (d > cur) return d;
        return -1;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) {
            if (mx < rx) listScroll -= (int) Math.signum(sy);
            else effScroll -= (int) Math.signum(sy);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event, doubleClick);
    }
}
