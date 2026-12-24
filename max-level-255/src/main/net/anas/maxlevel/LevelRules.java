package net.anas.maxlevel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantment;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The level rules, kept in config/maxlevel.json (every world) or in a world's own maxlevel.json.
 * There's no menu: change them with /maxlevel or by editing the file (then /maxlevel reload).
 * Minecraft can't store levels above 255, so 255 is the real ceiling.
 */
public final class LevelRules {
    public static final int CEILING = 255;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** The rules in effect right now (the server's, or the ones a server sent to this client). */
    public static volatile LevelRules active = defaults();
    private static final Map<Enchantment, String> IDS = Collections.synchronizedMap(new IdentityHashMap<>());

    /** false = Minecraft's normal max levels everywhere. */
    public boolean enabled = true;
    /** Max level for every enchantment that has no setting of its own (1 to 255). Never goes below Minecraft's normal max. */
    public int globalMax = 255;
    /** Per-enchantment max (1 to 255). 0 = keep Minecraft's normal max. Not listed = globalMax. */
    public Map<String, Integer> perEnchant = new LinkedHashMap<>();
    /** false = enchantments from other mods keep their normal max. */
    public boolean includeModdedEnchantments = true;
    /** Keeps the enchantments in safetyCapLevels at levels that still work. */
    public boolean safetyCaps = true;
    /** Lure above 5 stops fish from biting, Quick Charge above 5 stops crossbows loading, Multishot fires 2 arrows per level. */
    public Map<String, Integer> safetyCapLevels = new LinkedHashMap<>();
    /**
     * Anvils never say "Too Expensive!": any cost above this is lowered to it, so high-level books can go on items in survival.
     * 39 is the highest cost an anvil allows. 0 = normal Minecraft anvil costs.
     */
    public int anvilMaxCost = 39;
    /** Enchantments that normally clash can go together, like Sharpness and Smite (anvils, /enchant and other mods). */
    public boolean allowClashing = false;
    /** Any enchantment can go on any item (anvils, /enchant and other mods). */
    public boolean allowAnyItem = false;

    public static LevelRules defaults() {
        LevelRules r = new LevelRules();
        // Same as 1.0: these one-level enchantments and the curses stay normal.
        for (String s : new String[]{"silk_touch", "mending", "infinity", "channeling", "binding_curse", "vanishing_curse"}) {
            r.perEnchant.put("minecraft:" + s, 0);
        }
        r.fillSafety();
        return r;
    }

    private void fillSafety() {
        safetyCapLevels.putIfAbsent("minecraft:lure", 5);
        safetyCapLevels.putIfAbsent("minecraft:quick_charge", 5);
        safetyCapLevels.putIfAbsent("minecraft:multishot", 20);
    }

    public LevelRules sanitized() {
        globalMax = clamp(globalMax, 1, CEILING);
        anvilMaxCost = clamp(anvilMaxCost, 0, 39);
        if (perEnchant == null) perEnchant = new LinkedHashMap<>();
        if (safetyCapLevels == null) safetyCapLevels = new LinkedHashMap<>();
        perEnchant.replaceAll((k, v) -> v == null ? 0 : clamp(v, 0, CEILING));
        safetyCapLevels.replaceAll((k, v) -> v == null ? CEILING : clamp(v, 1, CEILING));
        fillSafety();
        return this;
    }

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    public String toJson() { return GSON.toJson(this); }

    public static LevelRules fromJson(String json) {
        LevelRules r = GSON.fromJson(json, LevelRules.class);
        return (r == null ? defaults() : r).sanitized();
    }

    /** What this enchantment would get without the safety caps. */
    public int wantedFor(String id, int original) {
        if (!enabled || id == null) return original;
        if (!includeModdedEnchantments && !id.startsWith("minecraft:")) return original;
        Integer own = perEnchant.get(id);
        int r = own == null ? globalMax : own == 0 ? original : own;
        return clamp(Math.max(r, original), 1, CEILING);
    }

    /** The safety cap for this enchantment, or 0 if it has none (or the caps are off). */
    public int safetyCapFor(String id, int original) {
        if (!safetyCaps || id == null) return 0;
        Integer c = safetyCapLevels.get(id);
        return c == null ? 0 : Math.max(c, original);
    }

    /** The max level for an enchantment with this id and this normal max. Never lower than the normal max. */
    public int maxFor(String id, int original) {
        int r = wantedFor(id, original);
        int cap = safetyCapFor(id, original);
        return cap > 0 ? Math.min(r, cap) : r;
    }

    // ---- enchantment -> id lookup, used by the mixin ----

    public static void index(HolderLookup.Provider registries) {
        try {
            registries.lookupOrThrow(Registries.ENCHANTMENT).listElements()
                    .forEach(h -> IDS.put(h.value(), h.key().identifier().toString()));
        } catch (Exception e) {
            System.err.println("[Max Level] Couldn't read enchantments: " + e);
        }
    }

    public static String idOf(Enchantment e) { return IDS.get(e); }

    // ---- files ----

    public static Path globalFile() { return FabricLoader.getInstance().getConfigDir().resolve("maxlevel.json"); }

    public static LevelRules read(Path f) {
        try {
            if (Files.exists(f)) return fromJson(Files.readString(f, StandardCharsets.UTF_8));
        } catch (Exception e) {
            System.err.println("[Max Level] Couldn't read " + f + " (fix it or delete it): " + e);
        }
        return null;
    }

    public void write(Path f) throws java.io.IOException {
        Files.createDirectories(f.getParent());
        Files.writeString(f, toJson(), StandardCharsets.UTF_8);
    }
}
