package dev.effectmenu.client;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Every registered effect (other mods' too), with categories and a short description. */
public final class Catalog {
    public record Info(Holder.Reference<MobEffect> holder, String id, String namespace, String name, String nameLower,
                       MobEffectCategory category, int color, Set<String> tags, String description, String search) {
        public boolean modded() { return !namespace.equals("minecraft"); }
    }

    /** Category key -> label, in sidebar order (after All/Favorites/Recent/Active). */
    public static final LinkedHashMap<String, String> CATEGORIES = new LinkedHashMap<>();
    static {
        CATEGORIES.put("positive", "Positive");
        CATEGORIES.put("negative", "Negative");
        CATEGORIES.put("neutral", "Neutral");
        CATEGORIES.put("movement", "Movement");
        CATEGORIES.put("combat", "Combat");
        CATEGORIES.put("defensive", "Defensive");
        CATEGORIES.put("vision", "Vision");
        CATEGORIES.put("environment", "Environmental");
        CATEGORIES.put("utility", "Utility");
        CATEGORIES.put("special", "Special");
        CATEGORIES.put("modded", "Modded");
    }

    private static final Map<String, String> DESC = new HashMap<>();
    private static final Map<String, Set<String>> TAGS = new HashMap<>();

    private static void v(String path, String desc, String... tags) {
        DESC.put("minecraft:" + path, desc);
        TAGS.put("minecraft:" + path, Set.of(tags));
    }

    static {
        v("speed", "Move faster. Each level adds 20% speed.", "movement");
        v("slowness", "Move slower. Each level takes away 15% speed.", "movement");
        v("haste", "Mine and attack faster.", "utility");
        v("mining_fatigue", "Mine and attack much slower.", "utility");
        v("strength", "Melee attacks deal 3 more damage per level.", "combat");
        v("instant_health", "Heals right away (4 health per level). Hurts undead mobs.", "defensive");
        v("instant_damage", "Deals damage right away (6 per level). Heals undead mobs.", "combat");
        v("jump_boost", "Jump higher and take less fall damage.", "movement");
        v("nausea", "Wobbles and warps your view.", "vision");
        v("regeneration", "Slowly heals you over time.", "defensive");
        v("resistance", "Take 20% less damage per level. Level 5 or higher blocks almost all damage.", "defensive");
        v("fire_resistance", "Immune to fire, lava and blaze fireballs.", "defensive", "environment");
        v("water_breathing", "Breathe underwater forever.", "environment");
        v("invisibility", "Mobs and players can't see you, unless you wear armor or hold items.", "vision", "utility");
        v("blindness", "Thick fog that limits how far you can see. Stops sprinting and critical hits.", "vision");
        v("night_vision", "See everything as if it were daytime, even underwater.", "vision", "utility");
        v("hunger", "Your hunger bar drains faster.", "utility");
        v("weakness", "Melee attacks deal 4 less damage per level.", "combat");
        v("poison", "Damage over time, but never below half a heart.", "combat");
        v("wither", "Damage over time that can kill you. Turns the health bar black.", "combat");
        v("health_boost", "Adds 2 extra hearts per level.", "defensive");
        v("absorption", "Adds 2 yellow hearts per level that soak up damage first.", "defensive");
        v("saturation", "Refills hunger and saturation.", "utility");
        v("glowing", "Shows an outline around you that everyone can see through walls.", "vision", "combat");
        v("levitation", "Float up into the air.", "movement");
        v("luck", "Better loot from fishing and chests.", "special");
        v("unluck", "Worse loot from fishing and chests.", "special");
        v("slow_falling", "Fall slowly and take no fall damage.", "movement");
        v("conduit_power", "Breathe underwater, see clearly underwater and mine faster there.", "environment");
        v("dolphins_grace", "Swim much faster.", "movement", "environment");
        v("bad_omen", "Entering a village starts a raid (or a trial chamber gets harder).", "special");
        v("hero_of_the_village", "Villagers give discounts and gifts.", "special");
        v("darkness", "The screen pulses dark. Comes from the Warden.", "vision");
        v("trial_omen", "Trial spawners near you become ominous.", "special");
        v("raid_omen", "A raid starts where you got this effect.", "special");
        v("wind_charged", "Releases a burst of wind when you die.", "special");
        v("weaving", "Spreads cobwebs when you die and helps you move through them.", "special");
        v("oozing", "Spawns slimes when you die.", "special");
        v("infested", "Silverfish sometimes come out when you are hit.", "special");
        v("breath_of_the_nautilus", "Slows how fast you run out of air underwater.", "environment");
    }

    private static List<Info> all;

    private Catalog() {}

    public static List<Info> all() {
        if (all == null) build();
        return all;
    }

    private static void build() {
        List<Info> list = new ArrayList<>();
        BuiltInRegistries.MOB_EFFECT.listElements().forEach(h -> {
            Identifier key = BuiltInRegistries.MOB_EFFECT.getKey(h.value());
            String id = key.toString();
            MobEffect e = h.value();
            String name = e.getDisplayName().getString();
            Set<String> tags = new java.util.HashSet<>(TAGS.getOrDefault(id, Set.of()));
            tags.add(switch (e.getCategory()) {
                case BENEFICIAL -> "positive";
                case HARMFUL -> "negative";
                default -> "neutral";
            });
            if (!key.getNamespace().equals("minecraft")) tags.add("modded");
            String kind = switch (e.getCategory()) {
                case BENEFICIAL -> "a good effect";
                case HARMFUL -> "a bad effect";
                default -> "a neutral effect";
            };
            String desc = DESC.getOrDefault(id, "Added by the mod \"" + key.getNamespace() + "\". It's " + kind + ".");
            String search = (name + " " + id + " " + desc + " " + String.join(" ", tags)).toLowerCase(Locale.ROOT);
            list.add(new Info(h, id, key.getNamespace(), name, name.toLowerCase(Locale.ROOT), e.getCategory(),
                    e.getColor(), tags, desc, search));
        });
        list.sort((a, b) -> a.nameLower().compareTo(b.nameLower()));
        all = list;
    }

    public static Info byId(String id) {
        for (Info i : all()) if (i.id().equals(id)) return i;
        return null;
    }

    public static String name(String id) {
        Info i = byId(id);
        return i == null ? id : i.name();
    }

    public static int categoryColor(MobEffectCategory c) {
        return switch (c) {
            case BENEFICIAL -> 0xFF7FD47F;
            case HARMFUL -> 0xFFFF7070;
            default -> 0xFFB0B0FF;
        };
    }
}
