package net.anas.maxenchantmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Named enchantment sets, saved in config/maxenchant-presets.json. name -> (enchantment id -> level). */
public final class Presets {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, Map<String, Integer>> all = new TreeMap<>();

    private Presets() {}

    private static Path file() { return EnchantRules.file().resolveSibling("maxenchant-presets.json"); }

    public static void load() {
        try {
            if (Files.exists(file())) {
                Map<String, Map<String, Integer>> m = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8),
                        new TypeToken<TreeMap<String, LinkedHashMap<String, Integer>>>() {}.getType());
                if (m != null) all = new TreeMap<>(m);
            }
        } catch (Exception e) {
            System.err.println("[Max Enchant] Couldn't read maxenchant-presets.json: " + e);
        }
    }

    private static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(all), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Max Enchant] Couldn't save presets: " + e);
        }
    }

    public static Iterable<String> names() { return all.keySet(); }

    public static Map<String, Integer> get(String name) { return all.get(name.toLowerCase(java.util.Locale.ROOT)); }

    public static void put(String name, Map<String, Integer> enchants) {
        all.put(name.toLowerCase(java.util.Locale.ROOT), enchants);
        save();
    }

    public static boolean remove(String name) {
        boolean had = all.remove(name.toLowerCase(java.util.Locale.ROOT)) != null;
        if (had) save();
        return had;
    }
}
