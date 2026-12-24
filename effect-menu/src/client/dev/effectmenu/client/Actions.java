package dev.effectmenu.client;

import dev.effectmenu.RemovePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Shared actions: presets, tools, random picks, and reading your active effects. */
public final class Actions {
    public static final String CHAOS = "Random Chaos";
    private static final Random R = new Random();

    private Actions() {}

    /** Your active effects by id. */
    public static Map<String, MobEffectInstance> active() {
        Map<String, MobEffectInstance> out = new HashMap<>();
        var p = Minecraft.getInstance().player;
        if (p == null) return out;
        for (MobEffectInstance i : p.getActiveEffects()) {
            out.put(BuiltInRegistries.MOB_EFFECT.getKey(i.getEffect().value()).toString(), i);
        }
        return out;
    }

    public static Spec specOf(String id, MobEffectInstance i) {
        Spec s = new Spec(id, i.isInfiniteDuration() ? -1 : Math.max(1, i.getDuration() / 20), i.getAmplifier() + 1);
        s.particles = i.isVisible();
        s.ambient = i.isAmbient();
        s.icon = i.showIcon();
        return s;
    }

    public static void applyPreset(Preset p) {
        if (p.name.equals(CHAOS) && p.effects.isEmpty()) {
            Net.apply(chaos(3, 2), "Random Chaos");
            return;
        }
        Net.apply(p.effects, "Preset " + p.name);
    }

    public static void removePresetEffects(Preset p) {
        List<String> ids = new ArrayList<>();
        for (Spec s : p.effects) ids.add(s.id);
        if (p.name.equals(CHAOS) && p.effects.isEmpty()) {
            Net.remove(RemovePayload.ALL, ids, "Turned off Random Chaos (cleared all effects)");
            return;
        }
        Net.remove(RemovePayload.LISTED, ids, "Removed " + p.name);
    }

    /** True if every effect in the preset is currently active on you. */
    public static boolean presetActive(Preset p) {
        if (p.effects.isEmpty()) return false;
        Map<String, MobEffectInstance> a = active();
        for (Spec s : p.effects) if (!a.containsKey(s.id)) return false;
        return true;
    }

    private static boolean excluded(Catalog.Info i) {
        return Config.get().randomExcluded.contains(i.id()) || i.holder().value().isInstantaneous();
    }

    /** Random effects. category: null = any, otherwise a Catalog category key. */
    public static List<Spec> random(int count, String category) {
        List<Catalog.Info> pool = new ArrayList<>();
        for (Catalog.Info i : Catalog.all()) {
            if (excluded(i)) continue;
            if (category != null && !i.tags().contains(category)) continue;
            pool.add(i);
        }
        List<Spec> out = new ArrayList<>();
        while (out.size() < count && !pool.isEmpty()) {
            Catalog.Info i = pool.remove(R.nextInt(pool.size()));
            out.add(randomSpec(i.id()));
        }
        return out;
    }

    public static List<Spec> chaos(int good, int bad) {
        List<Spec> out = new ArrayList<>(random(good, "positive"));
        out.addAll(random(bad, "negative"));
        return out;
    }

    public static Spec randomSpec(String id) {
        Config c = Config.get();
        Spec s = c.defaults.withId(id);
        if (c.randomLevels) s.level = 1 + R.nextInt(Math.max(1, Math.min(255, c.randomMaxLevel)));
        if (c.randomDurations) s.seconds = 10 + R.nextInt(Math.max(1, c.randomMaxSeconds - 9));
        return s;
    }

    public static boolean harmful(MobEffectInstance i) {
        return i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
    }
}
