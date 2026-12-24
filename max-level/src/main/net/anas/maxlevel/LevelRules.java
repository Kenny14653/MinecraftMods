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
 * The level rules. Saved in config/maxlevel.json for every world, or in a world's own maxlevel.json.
 * Minecraft stores enchantment levels in a single byte, so 255 is the real ceiling.
 */
public final class LevelRules {
    public static final int CEILING = 255;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** The rules in effect right now (server rules, or the ones a server sent to this client). */
    public static volatile LevelRules active = defaults();
    private static final Map<Enchantment, String> IDS = Collections.synchronizedMap(new IdentityHashMap<>());

    /** false = vanilla levels everywhere. */
    public boolean enabled = true;
    /** Max level for every enchantment without its own setting (1 to 255). */
    public int globalMax = 255;
    /** Keeps Lure and Quick Charge at 5, because higher levels break fishing and crossbows. */
    public boolean safetyCaps = true;
    /** Anvils (and /enchant) let incompatible enchantments go together, like Sharpness and Smite. */
    public boolean allowIncompatible = false;
    /** Anvils (and /enchant) accept any enchantment on any item. */
    public boolean anyItem = false;
    /** Per-enchantment max. 0 = keep Minecraft's normal max. Not listed = use globalMax. */
    public Map<String, Integer> perEnchant = new LinkedHashMap<>();

    public static LevelRules defaults() {
        LevelRules r = new LevelRules();
        // Same as 1.0: these one-level enchantments and the curses stay normal.
        for (String s : new String[]{"silk_touch", "mending", "infinity", "channeling", "binding_curse", "vanishing_curse"}) {
            r.perEnchant.put("minecraft:" + s, 0);
        }
        return r;
    }

    public LevelRules sanitized() {
        globalMax = Math.max(1, Math.min(CEILING, globalMax));
        if (perEnchant == null) perEnchant = new LinkedHashMap<>();
        perEnchant.replaceAll((k, v) -> v == null ? 0 : Math.max(0, Math.min(CEILING, v)));
        return this;
    }

    public LevelRules copy() { return fromJson(toJson()); }

    public String toJson() { return GSON.toJson(this); }

    public static LevelRules fromJson(String json) {
        LevelRules r = GSON.fromJson(json, LevelRules.class);
        return (r == null ? defaults() : r).sanitized();
    }

    /** The max level for an enchantment with this id and this normal max. */
    public int maxFor(String id, int original) {
        if (!enabled || id == null) return original;
        Integer own = perEnchant.get(id);
        int r = own == null ? globalMax : own == 0 ? original : own;
        r = Math.max(1, Math.min(CEILING, r));
        if (safetyCaps && (id.equals("minecraft:lure") || id.equals("minecraft:quick_charge"))) r = Math.min(r, Math.max(original, 5));
        return r;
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

    public static Path presetFolder() { return FabricLoader.getInstance().getConfigDir().resolve("maxlevel").resolve("presets"); }

    public static LevelRules read(Path f) {
        try {
            if (Files.exists(f)) return fromJson(Files.readString(f, StandardCharsets.UTF_8));
        } catch (Exception e) {
            System.err.println("[Max Level] Couldn't read " + f + ": " + e);
        }
        return null;
    }

    public void write(Path f) {
        try {
            Files.createDirectories(f.getParent());
            Files.writeString(f, toJson(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Max Level] Couldn't save " + f + ": " + e);
        }
    }
}
