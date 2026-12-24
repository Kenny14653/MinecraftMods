package dev.effectmenu.client;

import java.util.List;

/** Starter presets and the default makeup of each special tool. All of them can be edited in game. */
final class Defaults {
    private Defaults() {}

    private static Spec s(String path, int seconds, int level) { return new Spec("minecraft:" + path, seconds, level); }

    static List<Preset> presets() {
        return List.of(
                new Preset("Superhuman", "Strong, fast and tough", s("strength", 300, 2), s("speed", 300, 2), s("resistance", 300, 2)),
                new Preset("God Mode", "Very hard to hurt", s("resistance", 600, 5), s("regeneration", 600, 3), s("fire_resistance", 600, 1)),
                new Preset("Explorer", "See in the dark, breathe underwater, move fast", s("night_vision", 600, 1), s("water_breathing", 600, 1), s("speed", 600, 1)),
                new Preset("Builder", "Mine fast and see clearly", s("haste", 600, 2), s("night_vision", 600, 1)),
                new Preset("Combat", "For fights", s("strength", 180, 2), s("speed", 180, 2), s("regeneration", 180, 2)),
                new Preset("Underwater", "Live in the ocean", s("water_breathing", 600, 1), s("night_vision", 600, 1), s("dolphins_grace", 600, 1)),
                new Preset("Flight Support", "Never take fall damage", s("slow_falling", 300, 1), s("speed", 300, 1)),
                new Preset("Invisible", "Sneak around", s("invisibility", 300, 1), s("speed", 300, 1)),
                new Preset("Challenge Mode", "Make the game harder", s("slowness", 300, 1), s("weakness", 300, 1), s("blindness", 60, 1)));
    }

    static List<Preset> tools() {
        return List.of(
                new Preset("God Mode", "Defensive and healing effects", s("resistance", -1, 5), s("regeneration", -1, 3), s("fire_resistance", -1, 1), s("absorption", -1, 4)),
                new Preset("Super Speed", "Run very fast", s("speed", -1, 5)),
                new Preset("Super Jump", "Jump very high", s("jump_boost", -1, 3)),
                new Preset("Night Vision", "See in the dark", s("night_vision", -1, 1)),
                new Preset("Underwater", "Breathe and swim underwater", s("water_breathing", -1, 1), s("dolphins_grace", -1, 1), s("conduit_power", -1, 1)),
                new Preset("Invisible", "Turn invisible", s("invisibility", -1, 1)),
                new Preset("Glowing", "Show your outline through walls", s("glowing", -1, 1)),
                new Preset("Super Strength", "Hit much harder", s("strength", -1, 5)),
                new Preset("Regeneration", "Heal constantly", s("regeneration", -1, 3)),
                new Preset("Fireproof", "Ignore fire and lava", s("fire_resistance", -1, 1)),
                new Preset("Slow Motion", "Move in slow motion", s("slowness", -1, 3)),
                new Preset("Survival Assistance", "Easier survival", s("night_vision", -1, 1), s("saturation", -1, 1), s("haste", -1, 1), s("regeneration", -1, 1)),
                new Preset("Boss Mode", "Combat and defense", s("strength", -1, 3), s("resistance", -1, 3), s("speed", -1, 2), s("health_boost", -1, 5)),
                new Preset("Random Chaos", "3 random good and 2 random bad effects every time you turn it on"));
    }
}
