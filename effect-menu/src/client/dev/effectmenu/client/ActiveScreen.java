package dev.effectmenu.client;

import dev.effectmenu.RemovePayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Everything affecting you right now, with countdowns and quick controls. Also shows this session's history. */
public class ActiveScreen extends BaseScreen {
    private static final String[] SORTS = {"Time left", "Level", "Name"};
    private static int sort, scroll;
    private static boolean showHistory;
    private int x0, w, listY = 46, rows;

    public ActiveScreen() { super("Effect Menu: Active", 1); }

    @Override
    protected void init() {
        addNav();
        w = Math.min(520, width - 12);
        x0 = (width - w) / 2;
        int bw = (w - 6 * 3) / 7;
        int x = x0;
        button("Sort: " + SORTS[sort], x, 22, bw + 10, () -> { sort = (sort + 1) % SORTS.length; rebuildWidgets(); });
        x += bw + 13;
        button("- Good", x, 22, bw - 4, "Remove all good effects", () -> Net.remove(RemovePayload.BENEFICIAL, List.of(), "Removed good effects"));
        x += bw - 1;
        button("- Bad", x, 22, bw - 4, "Remove all bad effects", () -> Net.remove(RemovePayload.HARMFUL, List.of(), "Removed bad effects"));
        x += bw - 1;
        button("Clear all", x, 22, bw, () -> Net.remove(RemovePayload.ALL, List.of(), "Cleared all"));
        x += bw + 3;
        button("Save preset", x, 22, bw + 6, "Save what's active now as a preset", () -> {
            Map<String, MobEffectInstance> a = Actions.active();
            if (a.isEmpty()) { toast("No active effects"); return; }
            Preset p = new Preset();
            p.name = "Saved " + (Config.get().presets.size() + 1);
            a.forEach((id, i) -> p.effects.add(Actions.specOf(id, i)));
            p.icon = p.effects.get(0).id;
            Config.get().presets.add(p);
            Config.save();
            toast("Saved as \"" + p.name + "\"");
        });
        x += bw + 9;
        button("Keep all", x, 22, bw, "Keep every active effect going (Auto page)", () -> {
            Automation au = AutoRunner.current();
            Actions.active().forEach((id, i) -> { if (au.keep.stream().noneMatch(s -> s.id.equals(id))) au.keep.add(keepSpec(id, i)); });
            au.enabled = true;
            Config.save();
            toast("Keeping " + au.keep.size() + " effects active (Auto page)");
        });
        x += bw + 3;
        button(showHistory ? "Effects" : "History", x, 22, x0 + w - x, "Switch between your effects and this session's history",
                () -> { showHistory = !showHistory; rebuildWidgets(); });
        rows = Math.max(1, (height - listY - 20) / 20);
    }

    private static Spec keepSpec(String id, MobEffectInstance i) {
        Spec s = Actions.specOf(id, i);
        if (s.seconds >= 0) s.seconds = Math.max(60, Config.get().defaults.seconds < 0 ? 600 : Config.get().defaults.seconds);
        return s;
    }

    private List<Map.Entry<String, MobEffectInstance>> sorted() {
        List<Map.Entry<String, MobEffectInstance>> list = new ArrayList<>(Actions.active().entrySet());
        Comparator<Map.Entry<String, MobEffectInstance>> c = switch (sort) {
            case 1 -> Comparator.comparingInt(e -> -e.getValue().getAmplifier());
            case 2 -> Comparator.comparing(e -> Catalog.name(e.getKey()));
            default -> Comparator.comparingInt(e -> e.getValue().isInfiniteDuration() ? Integer.MAX_VALUE : e.getValue().getDuration());
        };
        list.sort(c);
        return list;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        panel(g, x0 - 2, listY - 2, x0 + w + 2, listY + rows * 20 + 2);
        if (showHistory) {
            List<String> h = Net.history;
            scroll = Math.max(0, Math.min(scroll, Math.max(0, h.size() - rows * 2)));
            for (int k = 0; k < rows * 2 && scroll + k < h.size(); k++) {
                g.text(font, fit(font, h.get(scroll + k), w - 8), x0 + 4, listY + 3 + k * 10, Theme.text(), false);
            }
            if (h.isEmpty()) g.text(font, "Nothing yet. Everything you apply or remove this session shows here.", x0 + 4, listY + 4, Theme.dim(), false);
            drawToast(g, width / 2, height - 14);
            return;
        }
        List<Map.Entry<String, MobEffectInstance>> list = sorted();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - rows)));
        Automation au = AutoRunner.current();
        for (int k = 0; k < rows && scroll + k < list.size(); k++) {
            String id = list.get(scroll + k).getKey();
            MobEffectInstance i = list.get(scroll + k).getValue();
            int y = listY + k * 20;
            if (mx >= x0 && mx < x0 + w && my >= y && my < y + 20) g.fill(x0, y, x0 + w, y + 20, Theme.hover());
            g.fill(x0, y + 1, x0 + 2, y + 19, Catalog.categoryColor(i.getEffect().value().getCategory()));
            icon(g, id, x0 + 5, y + 1, 18);
            boolean expiring = !i.isInfiniteDuration() && i.getDuration() < 200;
            g.text(font, fit(font, Catalog.name(id) + " " + Spec.roman(i.getAmplifier() + 1), w / 3), x0 + 27, y + 6, Theme.text(), false);
            g.text(font, EffectHud.time(i), x0 + 27 + w / 3 + 4, y + 6, expiring ? 0xFFFF5555 : 0xFF60E0FF, false);
            int bx = x0 + w - 4;
            boolean kept = au.keep.stream().anyMatch(s -> s.id.equals(id));
            String[] labels = {"[x]", kept ? "[Kept]" : "[Keep]", "[Refresh]", "[+1m]", "[-lvl]", "[+lvl]"};
            Runnable[] acts = {
                    () -> Net.remove(RemovePayload.LISTED, List.of(id), "Removed " + Catalog.name(id)),
                    () -> {
                        if (!au.keep.removeIf(s -> s.id.equals(id))) { au.keep.add(keepSpec(id, i)); au.enabled = true; }
                        Config.save();
                        toast(kept ? "No longer kept" : "Kept active (Auto page)");
                    },
                    () -> {
                        Spec s = Actions.specOf(id, i);
                        if (s.seconds >= 0) s.seconds = Config.get().defaults.seconds;
                        Net.apply(List.of(s), "Refreshed");
                    },
                    () -> {
                        Spec s = Actions.specOf(id, i);
                        if (s.seconds >= 0) s.seconds += 60;
                        Net.apply(List.of(s), "Extended");
                    },
                    () -> {
                        Spec s = Actions.specOf(id, i);
                        s.level = Math.max(1, s.level - 1);
                        Net.apply(List.of(s), "Lowered level");
                    },
                    () -> {
                        Spec s = Actions.specOf(id, i);
                        s.level = Math.min(255, s.level + 1);
                        Net.apply(List.of(s), "Raised level");
                    }};
            for (int b = 0; b < labels.length; b++) {
                bx -= font.width(labels[b]);
                link(g, labels[b], bx, y + 6, b == 0 ? 0xFFFF7070 : b == 1 && kept ? 0xFF60E060 : Theme.link(), acts[b]);
                bx -= 6;
            }
        }
        if (list.isEmpty()) g.text(font, "No active effects.", x0 + 6, listY + 6, Theme.dim(), false);
        g.text(font, list.size() + " active. Red times run out within 10 seconds. Kept effects are re-applied automatically.",
                x0, height - 14, Theme.dim(), false);
        drawToast(g, width / 2, height - 28);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sy != 0) { scroll -= (int) Math.signum(sy) * 2; if (scroll < 0) scroll = 0; return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
