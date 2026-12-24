package net.anas.maxenchantmod;

import java.util.List;

/**
 * When enchantments clash, the one earlier in this list wins when J (or Max all) picks a set by itself.
 * You can always pick your own set per item in the menu.
 */
public final class Priority {
    public static final List<String> ORDER = List.of(
            "minecraft:sharpness", "minecraft:protection", "minecraft:efficiency", "minecraft:fortune", "minecraft:silk_touch",
            "minecraft:unbreaking", "minecraft:mending", "minecraft:looting", "minecraft:fire_aspect", "minecraft:sweeping_edge",
            "minecraft:knockback", "minecraft:power", "minecraft:punch", "minecraft:flame", "minecraft:infinity",
            "minecraft:quick_charge", "minecraft:multishot", "minecraft:piercing", "minecraft:loyalty", "minecraft:channeling",
            "minecraft:impaling", "minecraft:riptide", "minecraft:feather_falling", "minecraft:depth_strider", "minecraft:frost_walker",
            "minecraft:soul_speed", "minecraft:swift_sneak", "minecraft:respiration", "minecraft:aqua_affinity", "minecraft:thorns",
            "minecraft:density", "minecraft:breach", "minecraft:wind_burst", "minecraft:smite", "minecraft:bane_of_arthropods",
            "minecraft:fire_protection", "minecraft:blast_protection", "minecraft:projectile_protection",
            "minecraft:luck_of_the_sea", "minecraft:lure", "minecraft:lunge");

    private Priority() {}

    public static int rank(String id) {
        int i = ORDER.indexOf(id);
        return i < 0 ? ORDER.size() : i;
    }
}
