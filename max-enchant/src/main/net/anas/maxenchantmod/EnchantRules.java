package net.anas.maxenchantmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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

/**
 * Settings, saved in config/maxenchant.json (same file as 1.0, and its whitelist still works).
 * No menu: edit the file and run /maxenchant reload, or use the /maxenchant commands.
 */
public final class EnchantRules {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static EnchantRules INSTANCE = new EnchantRules();

    /** Enchantments J may add (the 1.0 list). Empty = every enchantment. */
    public List<String> whitelist = new ArrayList<>(List.of("minecraft:sharpness", "minecraft:smite", "minecraft:bane_of_arthropods",
            "minecraft:knockback", "minecraft:fire_aspect", "minecraft:looting", "minecraft:sweeping_edge", "minecraft:efficiency",
            "minecraft:fortune", "minecraft:silk_touch", "minecraft:protection", "minecraft:fire_protection", "minecraft:blast_protection",
            "minecraft:projectile_protection", "minecraft:feather_falling", "minecraft:respiration", "minecraft:aqua_affinity",
            "minecraft:depth_strider", "minecraft:thorns", "minecraft:frost_walker", "minecraft:soul_speed", "minecraft:swift_sneak",
            "minecraft:unbreaking", "minecraft:mending", "minecraft:power", "minecraft:punch", "minecraft:flame", "minecraft:infinity",
            "minecraft:multishot", "minecraft:piercing", "minecraft:quick_charge", "minecraft:loyalty", "minecraft:impaling",
            "minecraft:riptide", "minecraft:channeling", "minecraft:lure", "minecraft:luck_of_the_sea", "minecraft:wind_burst",
            "minecraft:density", "minecraft:breach", "minecraft:lunge"));
    /** Enchantments from other mods are added too, even though they aren't on the whitelist. */
    public boolean includeModdedEnchantments = true;
    /** Enchantments J never adds (ids, or "somemod:*" for a whole mod). */
    public List<String> exclude = new ArrayList<>();
    /** Add curses too. */
    public boolean includeCurses = false;
    /** Highest level the mod adds (1 to 255). With Max Level installed, enchantments go up to their raised max. */
    public int levelCap = 255;
    /** Per-enchantment highest level, for example "minecraft:efficiency": 10. */
    public Map<String, Integer> perEnchantCap = new LinkedHashMap<>();
    /** false = add every fitting enchantment even if they normally clash (like 1.0). true = skip ones that clash with what's already on. */
    public boolean skipClashing = false;
    /** "random" (like 1.0), "silk_touch", "fortune" or "both". If the item already has one of them, J keeps to that one. */
    public String silkTouchOrFortune = "random";
    /** Let enchantments go on items that normally can't have them. */
    public boolean allowAnyItem = false;
    /** J on a plain book turns it into an enchanted book with everything. */
    public boolean enchantBooks = true;
    /** What Shift+J does: "gear" (armor and both hands) or "inventory" (every enchantable item you carry). */
    public String shiftJ = "gear";
    /** "everyone", "creative" (players in creative mode) or "operators". The world owner and operators can always use it. */
    public String whoCanUse = "everyone";
    /** Enchanting sound and particles. */
    public boolean soundAndParticles = true;
    /** Message above the hotbar after enchanting. */
    public boolean messages = true;
    /** Ticks to wait between uses, so holding J doesn't spam (20 = 1 second). */
    public int cooldownTicks = 5;
    /** How many steps Undo remembers per player. */
    public int undoSteps = 10;
    /** Write who enchanted what to the server log. */
    public boolean logActions = false;
    /** Players (UUIDs) who turned on auto max for the item in their hand. */
    public Set<String> autoMax = new HashSet<>();

    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("maxenchant.json"); }

    /** Loads the file. Returns null if it loaded, or the problem. */
    public static String load() {
        String problem = null;
        try {
            if (Files.exists(file())) {
                String text = Files.readString(file(), StandardCharsets.UTF_8);
                JsonObject o = JsonParser.parseString(text).getAsJsonObject();
                EnchantRules r = GSON.fromJson(o, EnchantRules.class);
                if (r != null) {
                    // A 1.0 file only had the whitelist: it's kept and the new settings are added around it.
                    // Older 2.0 test builds used other names for two settings.
                    if (o.has("blacklist") && !o.has("exclude")) r.exclude = GSON.fromJson(o.get("blacklist"), EnchantRules.class.getField("exclude").getGenericType());
                    if (o.has("allowCurses") && !o.has("includeCurses")) r.includeCurses = o.get("allowCurses").getAsBoolean();
                    INSTANCE = r.sanitized();
                }
            }
        } catch (Exception e) {
            problem = e.getMessage();
            System.err.println("[Max Enchant] Couldn't read config/maxenchant.json, keeping the current settings: " + e);
            return problem;
        }
        save();
        writeHelp();
        return null;
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(INSTANCE), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Max Enchant] Couldn't save config: " + e);
        }
    }

    public EnchantRules sanitized() {
        if (whitelist == null) whitelist = new ArrayList<>();
        if (exclude == null) exclude = new ArrayList<>();
        if (perEnchantCap == null) perEnchantCap = new LinkedHashMap<>();
        if (autoMax == null) autoMax = new HashSet<>();
        if (!"creative".equals(whoCanUse) && !"operators".equals(whoCanUse)) whoCanUse = "everyone";
        if (!List.of("random", "silk_touch", "fortune", "both").contains(silkTouchOrFortune)) silkTouchOrFortune = "random";
        if (!"inventory".equals(shiftJ)) shiftJ = "gear";
        levelCap = Math.max(1, Math.min(255, levelCap));
        cooldownTicks = Math.max(0, Math.min(200, cooldownTicks));
        undoSteps = Math.max(1, Math.min(50, undoSteps));
        return this;
    }

    static String normalize(String raw) {
        String s = raw.trim().toLowerCase(Locale.ROOT);
        return s.contains(":") ? s : "minecraft:" + s;
    }

    private static boolean matches(List<String> list, String id) {
        String ns = id.contains(":") ? id.substring(0, id.indexOf(':')) : "minecraft";
        for (String raw : list) {
            if (raw == null || raw.isBlank()) continue;
            String s = raw.trim().toLowerCase(Locale.ROOT);
            if (s.endsWith(":*") && ns.equals(s.substring(0, s.length() - 2))) return true;
            if (normalize(s).equals(id)) return true;
        }
        return false;
    }

    public boolean isExcluded(String id) { return matches(exclude, id); }

    /** Null if J may add this enchantment, otherwise why not. */
    public String check(String id, boolean curse) {
        if (curse && !includeCurses) return "curses are turned off";
        if (matches(exclude, id)) return "it's excluded";
        if (curse) return null;
        boolean anyWhite = whitelist.stream().anyMatch(s -> s != null && !s.isBlank());
        if (!anyWhite || matches(whitelist, id)) return null;
        if (includeModdedEnchantments && !id.startsWith("minecraft:")) return null;
        return "it isn't on the whitelist";
    }

    public int capFor(String id) {
        int c = levelCap;
        Integer own = perEnchantCap.get(id);
        if (own != null && own > 0) c = Math.min(c, own);
        return Math.max(1, Math.min(255, c));
    }

    /** A plain-text guide next to the config, since there's no menu. */
    private static void writeHelp() {
        String help = """
                Max Enchant 2.0 - settings guide (this file is rewritten each start; edit maxenchant.json instead)

                KEYS (change them in Options > Controls > Key Binds > Miscellaneous)
                  J             Max enchant the item in your hand. Keeps its enchantments and never lowers a level.
                  Shift+J       Max enchant your armor and both hands (or your whole inventory, see "shiftJ").
                  Not set yet:  Max enchant whole inventory, Undo, Repeat last, Copy off hand to main hand.

                COMMANDS (no cheats needed)
                  /maxenchant                  same as J
                  /maxenchant gear | inventory  armor and hands | every enchantable item you carry
                  /maxenchant undo             put back what the last action changed
                  /maxenchant repeat           put the last enchantments you made on the held item
                  /maxenchant copy             copy the off-hand item's enchantments onto the main-hand item
                  /maxenchant set <enchantment> <level>   one enchantment at any level (0 removes it)
                  /maxenchant clear            remove every enchantment from the held item
                  /maxenchant auto             auto max whatever you hold (on/off)
                  /maxenchant preset save|apply|delete <name>, /maxenchant preset list
                  /maxenchant settings         show the settings
                  World owner or operators only:
                  /maxenchant exclude <enchantment> | include <enchantment>
                  /maxenchant curses true|false, /maxenchant clashing true|false, /maxenchant cap <1-255>
                  /maxenchant reload           reload maxenchant.json after editing it

                SETTINGS (maxenchant.json)
                  whitelist                 enchantments J adds (empty list = all of them)
                  includeModdedEnchantments  also add other mods' enchantments (true/false)
                  exclude                   enchantments J never adds, e.g. "minecraft:thorns" or "somemod:*"
                  includeCurses             add curses too (true/false)
                  levelCap                  highest level added (1-255)
                  perEnchantCap             own cap per enchantment, e.g. {"minecraft:efficiency": 10}
                  skipClashing              skip enchantments that clash, like Sharpness + Smite (false = add them all, like 1.0)
                  silkTouchOrFortune        "random", "silk_touch", "fortune" or "both"
                  allowAnyItem              put enchantments on items that normally can't have them
                  enchantBooks              J on a book makes an enchanted book with everything
                  shiftJ                    "gear" or "inventory"
                  whoCanUse                 "everyone", "creative" or "operators" (the world owner can always use it)
                  soundAndParticles, messages, cooldownTicks, undoSteps, logActions

                Presets are saved in maxenchant-presets.json.
                """;
        try {
            Files.writeString(file().resolveSibling("maxenchant-help.txt"), help, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }
}
