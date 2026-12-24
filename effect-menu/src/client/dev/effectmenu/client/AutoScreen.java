package dev.effectmenu.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Automation: keep effects going, react to situations, timers, and per-world settings. */
public class AutoScreen extends BaseScreen {
    private static String timerPreset = "";
    private static String timerSeconds = "60";
    private int x0, w, colW, timersY;

    public AutoScreen() { super("Effect Menu: Automation", 5); }

    private static List<String> presetNames() {
        List<String> n = new ArrayList<>();
        n.add("");
        for (Preset p : Config.get().presets) n.add(p.name);
        for (Preset p : Config.get().tools) if (!n.contains(p.name) && !p.effects.isEmpty()) n.add(p.name);
        return n;
    }

    private static String next(String cur) {
        List<String> n = presetNames();
        return n.get((n.indexOf(cur) + 1) % n.size());
    }

    private static String show(String p) { return p == null || p.isEmpty() ? "none" : p; }

    private void presetButton(int x, int y, String label, String tip, Supplier<String> get, Consumer<String> set) {
        button(label + ": " + show(get.get()), x, y, colW, tip + " (click to pick a preset)", () -> {
            set.accept(next(get.get()));
            Config.save();
            rebuildWidgets();
        });
    }

    @Override
    protected void init() {
        addNav();
        Automation a = AutoRunner.current();
        w = Math.min(560, width - 12);
        x0 = (width - w) / 2;
        colW = (w - 6) / 2;
        int lx = x0, rx = x0 + colW + 6, y = 22;
        button(a.enabled ? "Automation: ON" : "Automation: OFF", lx, y, colW, "Turns every automatic rule on or off", () -> {
            a.enabled = !a.enabled; Config.save(); rebuildWidgets();
        });
        button(AutoRunner.worldHasOwn() ? "Settings: this world only" : "Settings: all worlds", rx, y, colW,
                "Use separate automation settings for " + AutoRunner.worldName(), () -> {
                    AutoRunner.setWorldOwn(!AutoRunner.worldHasOwn()); rebuildWidgets();
                });
        y += 24;
        button("Kept active: " + a.keep.size() + " effects [clear]", lx, y, colW, "Effects re-applied when they run out. Add them on the Active page with [Keep]", () -> {
            a.keep.clear(); Config.save(); rebuildWidgets();
        });
        button(a.removeHarmful ? "Remove bad effects: ON" : "Remove bad effects: OFF", rx, y, colW, "Removes every harmful effect as soon as you get it", () -> {
            a.removeHarmful = !a.removeHarmful; Config.save(); rebuildWidgets();
        });
        y += 20;
        presetButton(lx, y, "When joining", "Apply a preset when you join this world", () -> a.onJoin, v -> a.onJoin = v);
        presetButton(rx, y, "After respawn", "Apply a preset after you respawn", () -> a.onRespawn, v -> a.onRespawn = v);
        y += 20;
        button(a.restoreOnRespawn ? "Restore effects after death: ON" : "Restore effects after death: OFF", lx, y, colW,
                "Give back the effects you had when you died", () -> { a.restoreOnRespawn = !a.restoreOnRespawn; Config.save(); rebuildWidgets(); });
        presetButton(rx, y, "Rotate", "Cycle through a preset's effects one at a time", () -> a.rotation, v -> a.rotation = v);
        y += 20;
        presetButton(lx, y, "Low health", "Apply a preset when your health is low", () -> a.lowHealth, v -> a.lowHealth = v);
        EditBox rot = new EditBox(font, rx + colW - 40, y, 40, 18, Component.literal("Seconds"));
        rot.setValue(String.valueOf(a.rotationSeconds));
        rot.setResponder(s -> { a.rotationSeconds = parseInt(s, a.rotationSeconds, 5, 3600); Config.save(); });
        addRenderableWidget(rot);
        EditBox hearts = new EditBox(font, lx + colW - 30, y + 20, 30, 18, Component.literal("Hearts"));
        hearts.setValue(String.valueOf(a.lowHealthHearts));
        hearts.setResponder(s -> { a.lowHealthHearts = parseInt(s, a.lowHealthHearts, 1, 50); Config.save(); });
        addRenderableWidget(hearts);
        y += 40;
        presetButton(lx, y, "In water", "Apply a preset while you're in water", () -> a.inWater, v -> a.inWater = v);
        presetButton(rx, y, "On fire", "Apply a preset when you catch fire", () -> a.onFire, v -> a.onFire = v);
        y += 20;
        presetButton(lx, y, "In the Nether", "Apply a preset while you're in the Nether", () -> a.inNether, v -> a.inNether = v);
        presetButton(rx, y, "At night", "Apply a preset at night in the Overworld", () -> a.atNight, v -> a.atNight = v);
        y += 26;
        timersY = y;
        presetButton(lx, y + 10, "Timer preset", "The preset the timer buttons use", () -> timerPreset, v -> timerPreset = v);
        EditBox secs = new EditBox(font, rx, y + 10, 50, 18, Component.literal("Seconds"));
        secs.setValue(timerSeconds);
        secs.setResponder(s -> timerSeconds = s);
        addRenderableWidget(secs);
        int bw = (colW - 58) / 2;
        button("Apply later", rx + 54, y + 10, bw, "Apply the preset after that many seconds", () -> timer(true));
        button("Remove later", rx + 56 + bw, y + 10, colW - 56 - bw, "Remove the preset's effects after that many seconds", () -> timer(false));
    }

    private void timer(boolean apply) {
        Preset p = Config.findPreset(timerPreset);
        if (p == null) { toast("Pick a timer preset first"); return; }
        int s = parseSeconds(timerSeconds, 60);
        if (s < 0) s = 60;
        String label = (apply ? "Apply " : "Remove ") + p.name;
        AutoRunner.schedule(label, s, () -> { if (apply) Actions.applyPreset(p); else Actions.removePresetEffects(p); });
        toast(label + " in " + Spec.durationText(s));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        Automation a = AutoRunner.current();
        int rx = x0 + colW + 6;
        g.text(font, "every (s):", rx + colW - 96, 22 + 24 + 20 + 20 + 20 + 5, Theme.dim(), false);
        g.text(font, "at or below (hearts):", x0 + colW - 140, 22 + 24 + 20 + 20 + 20 + 25, Theme.dim(), false);
        g.text(font, "Timers (work even when automation is off; cleared when you leave the world)", x0, timersY, Theme.text(), false);
        int y = timersY + 32;
        if (AutoRunner.timers.isEmpty()) g.text(font, "No timers running.", x0, y, Theme.dim(), false);
        for (AutoRunner.Timer t : new ArrayList<>(AutoRunner.timers)) {
            if (y > height - 26) break;
            g.text(font, t.label + " in " + Spec.durationText(Math.max(1, t.ticksLeft / 20)), x0, y, Theme.text(), false);
            link(g, "[cancel]", x0 + 200, y, 0xFFFF7070, () -> AutoRunner.timers.remove(t));
            y += 11;
        }
        String status = !Net.available() ? "This server doesn't have Effect Menu 2.0, so automation can't run here."
                : !Net.allowed ? "Paused: this server doesn't let you use Effect Menu right now."
                : a.enabled ? "Automation is on" + (AutoRunner.worldHasOwn() ? " for " + AutoRunner.worldName() : "") + "."
                : "Automation is off. Turn it on at the top left.";
        g.text(font, status, x0, height - 12, !Net.available() || !Net.allowed ? 0xFFFF8080 : Theme.dim(), false);
        drawToast(g, width / 2, height - 26);
    }
}
