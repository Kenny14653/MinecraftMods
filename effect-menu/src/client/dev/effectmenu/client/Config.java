package dev.effectmenu.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Everything Effect Menu remembers, saved in config/effectmenu.json. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    // Browser
    public List<String> favorites = new ArrayList<>();
    public List<Spec> recent = new ArrayList<>();
    public List<String> searchHistory = new ArrayList<>();
    public String lastCategory = "all";
    public String lastSearch = "";
    public int sort = 0;
    public int columns = 1;
    public Spec defaults = new Spec(null, 60, 1);
    // Presets and tools
    public List<Preset> presets = new ArrayList<>();
    public List<Preset> tools = new ArrayList<>();
    public boolean presetsCreated = false;
    // Random generator
    public List<String> randomExcluded = new ArrayList<>();
    public boolean randomLevels = false;
    public int randomMaxLevel = 5;
    public boolean randomDurations = false;
    public int randomMaxSeconds = 300;
    public int randomCategory = 0;
    // Automation: "*" is the shared profile, other keys are worlds using their own
    public Map<String, Automation> automation = new HashMap<>();
    // HUD
    public boolean hudEnabled = false;
    public boolean hudVertical = true;
    public int hudCorner = 1;
    public int hudX = 4, hudY = 4;
    public int hudIconSize = 1;
    public int hudTextColor = 0;
    public boolean hudShowLevel = true;
    public boolean hudShowTime = true;
    public boolean hudWarnings = true;
    public List<String> hudHidden = new ArrayList<>();
    // Look
    public int theme = 0;
    public int accent = 0;
    public int opacity = 2;
    public boolean compact = false;

    public static Config get() {
        if (instance == null) load();
        return instance;
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("effectmenu.json"); }

    public static Path presetFolder() { return FabricLoader.getInstance().getConfigDir().resolve("effectmenu").resolve("presets"); }

    public static void load() {
        try {
            if (Files.exists(file())) instance = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Config.class);
        } catch (Exception e) {
            System.err.println("[Effect Menu] Couldn't read config, starting fresh: " + e);
        }
        if (instance == null) instance = new Config();
        instance.fix();
    }

    private void fix() {
        if (favorites == null) favorites = new ArrayList<>();
        if (recent == null) recent = new ArrayList<>();
        if (searchHistory == null) searchHistory = new ArrayList<>();
        if (presets == null) presets = new ArrayList<>();
        if (tools == null) tools = new ArrayList<>();
        if (randomExcluded == null) randomExcluded = new ArrayList<>();
        if (automation == null) automation = new HashMap<>();
        if (hudHidden == null) hudHidden = new ArrayList<>();
        if (defaults == null) defaults = new Spec(null, 60, 1);
        if (!presetsCreated) {
            presets.addAll(Defaults.presets());
            presetsCreated = true;
        }
        if (tools.isEmpty()) tools.addAll(Defaults.tools());
        automation.computeIfAbsent("*", k -> new Automation());
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(get()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Effect Menu] Couldn't save config: " + e);
        }
    }

    public static Gson gson() { return GSON; }

    // ---- helpers ----

    public static boolean isFavorite(String id) { return get().favorites.contains(id); }

    public static void toggleFavorite(String id) {
        if (!get().favorites.remove(id)) get().favorites.add(id);
        save();
    }

    public static void addRecent(Spec s) {
        List<Spec> r = get().recent;
        r.removeIf(x -> x.id.equals(s.id));
        r.add(0, s.copy());
        while (r.size() > 30) r.remove(r.size() - 1);
    }

    public static void addSearch(String q) {
        q = q.trim();
        if (q.length() < 2) return;
        List<String> h = get().searchHistory;
        h.remove(q);
        h.add(0, q);
        while (h.size() > 10) h.remove(h.size() - 1);
    }

    public static Preset findPreset(String name) {
        if (name == null || name.isEmpty()) return null;
        for (Preset p : get().presets) if (p.name.equals(name)) return p;
        for (Preset p : get().tools) if (p.name.equals(name)) return p;
        return null;
    }
}
