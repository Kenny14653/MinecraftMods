package net.anas.maxenchantmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Server rules, saved in config/maxenchant.json (the 1.0 whitelist is kept and still works). */
public final class EnchantRules {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static EnchantRules INSTANCE = new EnchantRules();

    /** Enchantments the mod may add. Empty = every enchantment (curses still follow allowCurses). */
    public List<String> whitelist = new ArrayList<>(List.of("minecraft:sharpness", "minecraft:smite", "minecraft:bane_of_arthropods",
            "minecraft:knockback", "minecraft:fire_aspect", "minecraft:looting", "minecraft:sweeping_edge", "minecraft:efficiency",
            "minecraft:fortune", "minecraft:silk_touch", "minecraft:protection", "minecraft:fire_protection", "minecraft:blast_protection",
            "minecraft:projectile_protection", "minecraft:feather_falling", "minecraft:respiration", "minecraft:aqua_affinity",
            "minecraft:depth_strider", "minecraft:thorns", "minecraft:frost_walker", "minecraft:soul_speed", "minecraft:swift_sneak",
            "minecraft:unbreaking", "minecraft:mending", "minecraft:power", "minecraft:punch", "minecraft:flame", "minecraft:infinity",
            "minecraft:multishot", "minecraft:piercing", "minecraft:quick_charge", "minecraft:loyalty", "minecraft:impaling",
            "minecraft:riptide", "minecraft:channeling", "minecraft:lure", "minecraft:luck_of_the_sea", "minecraft:wind_burst",
            "minecraft:density", "minecraft:breach", "minecraft:lunge"));
    /** Enchantments nobody can add (ids, or "somemod:*"). */
    public List<String> blacklist = new ArrayList<>();
    /** "everyone", "creative" (players in creative mode) or "operators". The singleplayer owner and operators can always use it. */
    public String whoCanUse = "everyone";
    /** Highest level anyone can set (1 to 255). */
    public int levelCap = 255;
    /** Per-enchantment highest level. */
    public Map<String, Integer> perEnchantCap = new LinkedHashMap<>();
    /** Let enchantments that normally clash go together (1.0 did this when maxing everything). */
    public boolean allowIncompatible = true;
    /** Let enchantments go on items that normally can't have them. */
    public boolean allowAnyItem = false;
    public boolean allowCurses = false;
    public boolean logActions = false;
    /** Players (UUIDs) who turned on auto max for the item in their hand. */
    public Set<String> autoMax = new HashSet<>();

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("maxenchant.json"); }

    public static void load() {
        try {
            if (Files.exists(file())) {
                EnchantRules r = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), EnchantRules.class);
                if (r != null) INSTANCE = r.sanitized();
            }
        } catch (Exception e) {
            System.err.println("[Max Enchant] Couldn't read config, using defaults: " + e);
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(INSTANCE), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Max Enchant] Couldn't save config: " + e);
        }
    }

    public String toJson() {
        Set<String> keep = autoMax;
        autoMax = new HashSet<>();
        String s = GSON.toJson(this);
        autoMax = keep;
        return s;
    }

    public static EnchantRules fromJson(String json) {
        EnchantRules r = GSON.fromJson(json, EnchantRules.class);
        return (r == null ? new EnchantRules() : r).sanitized();
    }

    public EnchantRules sanitized() {
        if (whitelist == null) whitelist = new ArrayList<>();
        if (blacklist == null) blacklist = new ArrayList<>();
        if (perEnchantCap == null) perEnchantCap = new LinkedHashMap<>();
        if (autoMax == null) autoMax = new HashSet<>();
        if (!"creative".equals(whoCanUse) && !"operators".equals(whoCanUse)) whoCanUse = "everyone";
        levelCap = Math.max(1, Math.min(255, levelCap));
        return this;
    }

    private static boolean matches(List<String> list, String id) {
        String ns = id.contains(":") ? id.substring(0, id.indexOf(':')) : "minecraft";
        for (String raw : list) {
            String s = raw.trim().toLowerCase(Locale.ROOT);
            if (s.isEmpty()) continue;
            if (s.endsWith(":*") && ns.equals(s.substring(0, s.length() - 2))) return true;
            if (!s.contains(":")) s = "minecraft:" + s;
            if (s.equals(id)) return true;
        }
        return false;
    }

    /** Null if this enchantment may be added, otherwise why not. */
    public String check(String id, boolean curse) {
        if (curse && !allowCurses) return "curses are turned off";
        if (matches(blacklist, id)) return "it's blocked";
        boolean anyWhite = whitelist.stream().anyMatch(s -> !s.isBlank());
        if (anyWhite && !matches(whitelist, id) && !curse) return "it isn't on the allowed list";
        return null;
    }

    public int capFor(String id) {
        int c = levelCap;
        Integer own = perEnchantCap.get(id);
        if (own != null && own > 0) c = Math.min(c, own);
        return Math.max(1, Math.min(255, c));
    }
}
