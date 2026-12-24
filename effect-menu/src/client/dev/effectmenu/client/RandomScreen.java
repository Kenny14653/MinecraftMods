package dev.effectmenu.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Random effect generators, with a "never pick" list. Results show first, then you apply them. */
public class RandomScreen extends BaseScreen {
    private static List<Spec> result = new ArrayList<>();
    private static int lastGen = -1;
    private record Gen(String label, String tip, Supplier<List<Spec>> make) {}
    private final List<Gen> gens = new ArrayList<>();
    private TickList exclusions;
    private int x0, w, resultY;

    public RandomScreen() { super("Effect Menu: Random", 4); }

    private static String catKey(int i) {
        List<String> keys = new ArrayList<>(Catalog.CATEGORIES.keySet());
        return keys.get(Math.floorMod(i, keys.size()));
    }

    @Override
    protected void init() {
        addNav();
        Config c = Config.get();
        gens.clear();
        gens.add(new Gen("Good effect", "One random good effect", () -> Actions.random(1, "positive")));
        gens.add(new Gen("Bad effect", "One random bad effect", () -> Actions.random(1, "negative")));
        gens.add(new Gen("Any effect", "One random effect of any kind", () -> Actions.random(1, null)));
        gens.add(new Gen("Combo of 3", "Three random effects", () -> Actions.random(3, null)));
        gens.add(new Gen("Combo of 5", "Five random effects", () -> Actions.random(5, null)));
        gens.add(new Gen("Combo of 10", "Ten random effects", () -> Actions.random(10, null)));
        gens.add(new Gen("Good + bad mix", "Two good and two bad effects", () -> Actions.chaos(2, 2)));
        gens.add(new Gen("Challenge", "Three bad effects to make things harder", () -> Actions.random(3, "negative")));
        gens.add(new Gen("From category", "One random effect from the category picked below", () -> Actions.random(1, catKey(c.randomCategory))));
        gens.add(new Gen("Surprise me!", "2 to 6 random effects with random levels and times", () -> {
            boolean l = c.randomLevels, d = c.randomDurations;
            c.randomLevels = true; c.randomDurations = true;
            List<Spec> r = Actions.random(2 + new java.util.Random().nextInt(5), null);
            c.randomLevels = l; c.randomDurations = d;
            return r;
        }));

        int exW = Math.min(170, width / 3);
        w = width - exW - 24;
        x0 = 6;
        int colsN = 2, bw = (w - 4) / colsN;
        for (int k = 0; k < gens.size(); k++) {
            Gen gen = gens.get(k);
            final int fk = k;
            button(gen.label(), x0 + (k % colsN) * (bw + 4), 22 + (k / colsN) * 20, bw, gen.tip(), () -> generate(fk));
        }
        int y = 22 + ((gens.size() + 1) / 2) * 20 + 4;
        int half = (w - 4) / 2;
        button("Category: " + Catalog.CATEGORIES.get(catKey(c.randomCategory)), x0, y, half, "Used by \"From category\"", () -> {
            c.randomCategory++; Config.save(); rebuildWidgets();
        });
        button(c.randomLevels ? "Levels: random" : "Levels: from Effects page", x0 + half + 4, y, half,
                "Random levels (up to the max below) or the level set on the Effects page", () -> {
                    c.randomLevels = !c.randomLevels; Config.save(); rebuildWidgets();
                });
        y += 20;
        button(c.randomDurations ? "Times: random" : "Times: from Effects page", x0, y, half,
                "Random times (10 seconds up to the max below) or the time set on the Effects page", () -> {
                    c.randomDurations = !c.randomDurations; Config.save(); rebuildWidgets();
                });
        EditBox maxL = new EditBox(font, x0 + half + 4 + 64, y, 34, 18, Component.literal("Max level"));
        maxL.setValue(String.valueOf(c.randomMaxLevel));
        maxL.setResponder(s -> c.randomMaxLevel = parseInt(s, c.randomMaxLevel, 1, 255));
        addRenderableWidget(maxL);
        y += 20;
        EditBox maxS = new EditBox(font, x0 + 80, y, 60, 18, Component.literal("Max seconds"));
        maxS.setValue(String.valueOf(c.randomMaxSeconds));
        maxS.setResponder(s -> c.randomMaxSeconds = parseInt(s, c.randomMaxSeconds, 10, 86400));
        addRenderableWidget(maxS);
        y += 26;
        resultY = y;
        int by = Math.min(height - 22, resultY + 60);
        int q = (w - 9) / 4;
        button("Apply", x0, by, q, () -> { if (!result.isEmpty()) Net.apply(result, "Random"); else toast("Pick a generator first"); });
        button("Reroll", x0 + q + 3, by, q, () -> { if (lastGen >= 0) generate(lastGen); });
        button("Tick them", x0 + 2 * (q + 3), by, q, "Tick these on the Effects page", () -> {
            for (Spec s : result) EffectsScreen.selection.put(s.id, s.copy());
            toast("Ticked on the Effects page");
        });
        button("Save preset", x0 + 3 * (q + 3), by, w - 3 * (q + 3), () -> {
            if (result.isEmpty()) return;
            Preset p = new Preset();
            p.name = "Random " + (c.presets.size() + 1);
            for (Spec s : result) p.effects.add(s.copy());
            p.icon = p.effects.get(0).id;
            c.presets.add(p);
            Config.save();
            toast("Saved as \"" + p.name + "\"");
        });

        int ex = width - exW - 8;
        EditBox f = new EditBox(font, ex, 34, exW, 16, Component.literal("Filter"));
        f.setHint(Component.literal("Filter..."));
        addRenderableWidget(f);
        exclusions = new TickList(ex, 54, exW, height - 54 - 8, id -> c.randomExcluded.contains(id), id -> {
            if (!c.randomExcluded.remove(id)) c.randomExcluded.add(id);
            Config.save();
        });
        f.setResponder(s -> exclusions.filter = s);
    }

    private void generate(int k) {
        lastGen = k;
        result = new ArrayList<>(gens.get(k).make().get());
        if (result.isEmpty()) toast("Nothing left to pick (check the Never pick list)");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        int half = (w - 4) / 2;
        g.text(font, "Max level:", x0 + half + 6, resultY - 41, Theme.dim(), false);
        g.text(font, "Max time (s):", x0, resultY - 21, Theme.dim(), false);
        panel(g, x0 - 2, resultY - 2, x0 + w + 2, resultY + 54);
        if (result.isEmpty()) {
            g.text(font, "Pick a generator. The result shows here first.", x0 + 4, resultY + 4, Theme.dim(), false);
        } else {
            int x = x0 + 4, y = resultY + 2;
            for (Spec s : result) {
                String t = Catalog.name(s.id) + " " + Spec.roman(s.level) + " (" + Spec.durationText(s.seconds) + ")";
                int tw = font.width(t) + 18;
                if (x + tw > x0 + w) { x = x0 + 4; y += 17; }
                if (y > resultY + 40) break;
                icon(g, s.id, x, y, 14);
                Catalog.Info i = Catalog.byId(s.id);
                g.text(font, t, x + 16, y + 3, i == null ? Theme.text() : Catalog.categoryColor(i.category()), false);
                x += tw + 6;
            }
        }
        int ex = width - Math.min(170, width / 3) - 8;
        g.text(font, "Never pick (" + Config.get().randomExcluded.size() + ")", ex, 23, Theme.text(), false);
        exclusions.draw(g, mx, my);
        drawToast(g, x0 + w / 2, height - 36);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0 && exclusions.scroll(mx, my, sy)) return true;
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
