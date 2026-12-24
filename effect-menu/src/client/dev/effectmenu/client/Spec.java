package dev.effectmenu.client;

import dev.effectmenu.EffectSpec;

/** An effect with its settings, as saved in presets. seconds -1 = infinite. */
public final class Spec {
    public String id;
    public int seconds = 60;
    public int level = 1;
    public boolean particles = true;
    public boolean ambient = false;
    public boolean icon = true;

    public Spec() {}

    public Spec(String id, int seconds, int level) {
        this.id = id;
        this.seconds = seconds;
        this.level = level;
    }

    public Spec copy() {
        Spec s = new Spec(id, seconds, level);
        s.particles = particles;
        s.ambient = ambient;
        s.icon = icon;
        return s;
    }

    public Spec withId(String newId) {
        Spec s = copy();
        s.id = newId;
        return s;
    }

    public EffectSpec toNet() {
        int ticks = seconds < 0 ? -1 : (int) Math.min(Integer.MAX_VALUE, Math.max(1L, seconds) * 20L);
        return new EffectSpec(id, ticks, Math.max(0, Math.min(255, level - 1)), particles, ambient, icon);
    }

    public static String durationText(int seconds) {
        if (seconds < 0) return "\u221e";
        if (seconds < 60) return seconds + "s";
        if (seconds < 3600) return (seconds / 60) + "m" + (seconds % 60 == 0 ? "" : " " + seconds % 60 + "s");
        return (seconds / 3600) + "h" + (seconds % 3600 / 60 == 0 ? "" : " " + seconds % 3600 / 60 + "m");
    }

    public static String roman(int level) {
        if (level <= 0) return "";
        if (level > 10) return String.valueOf(level);
        return new String[]{"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"}[level - 1];
    }
}
