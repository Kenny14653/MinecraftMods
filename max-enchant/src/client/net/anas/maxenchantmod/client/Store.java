package net.anas.maxenchantmod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the menu remembers, saved in config/maxenchant-client.json. */
public final class Store {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Store instance;

    public static final class Preset {
        public String name;
        public String description = "";
        /** Enchantment id -> level. -1 = the highest level allowed. */
        public LinkedHashMap<String, Integer> enchants = new LinkedHashMap<>();

        public Preset() {}

        public Preset(String name, String description, String... ids) {
            this.name = name;
            this.description = description;
            for (String id : ids) enchants.put("minecraft:" + id, -1);
        }

        public Preset copy(String newName) {
            Preset p = new Preset();
            p.name = newName;
            p.description = description;
            p.enchants = new LinkedHashMap<>(enchants);
            return p;
        }
    }

    public List<String> favorites = new ArrayList<>();
    public List<String> recent = new ArrayList<>();
    /** Item id -> the enchantments J puts on that kind of item. Not listed = J picks a clash-free set itself. */
    public Map<String, List<String>> jChoices = new java.util.HashMap<>();
    public List<Preset> presets = new ArrayList<>();
    public boolean presetsCreated = false;
    public String category = "fits";
    public String search = "";
    public int silk = 0;
    public int randomMin = 1, randomMax = 10, multiplier = 2;

    public static Store get() {
        if (instance == null) {
            try {
                if (Files.exists(file())) instance = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Store.class);
            } catch (Exception e) {
                System.err.println("[Max Enchant] Couldn't read client settings: " + e);
            }
            if (instance == null) instance = new Store();
            if (instance.favorites == null) instance.favorites = new ArrayList<>();
            if (instance.recent == null) instance.recent = new ArrayList<>();
            if (instance.presets == null) instance.presets = new ArrayList<>();
            if (instance.jChoices == null) instance.jChoices = new java.util.HashMap<>();
            if (!instance.presetsCreated) {
                instance.presets.addAll(defaults());
                instance.presetsCreated = true;
                save();
            }
        }
        return instance;
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("maxenchant-client.json"); }

    public static Path presetFolder() { return FabricLoader.getInstance().getConfigDir().resolve("maxenchant").resolve("presets"); }

    public static Gson gson() { return GSON; }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(get()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Max Enchant] Couldn't save client settings: " + e);
        }
    }

    public static void addRecent(Map<String, Integer> plan) {
        List<String> r = get().recent;
        for (String id : plan.keySet()) { r.remove(id); r.add(0, id); }
        while (r.size() > 20) r.remove(r.size() - 1);
    }

    static List<Preset> defaults() {
        return List.of(
                new Preset("Ultimate Sword", "Everything a sword can have", "sharpness", "looting", "fire_aspect", "knockback", "sweeping_edge", "unbreaking", "mending"),
                new Preset("Fortune Pickaxe", "More ore drops", "efficiency", "fortune", "unbreaking", "mending"),
                new Preset("Silk Touch Pickaxe", "Blocks drop themselves", "efficiency", "silk_touch", "unbreaking", "mending"),
                new Preset("Ultimate Axe", "Chop and fight", "sharpness", "efficiency", "unbreaking", "mending"),
                new Preset("Ultimate Bow", "Infinite arrows, big damage", "power", "punch", "flame", "infinity", "unbreaking"),
                new Preset("Ultimate Crossbow", "Fast loading, piercing shots", "quick_charge", "piercing", "unbreaking", "mending"),
                new Preset("Ultimate Armor", "Each piece gets what fits it", "protection", "unbreaking", "mending", "thorns", "respiration",
                        "aqua_affinity", "feather_falling", "depth_strider", "swift_sneak", "soul_speed"),
                new Preset("Ultimate Trident", "Comes back and calls lightning", "loyalty", "impaling", "channeling", "unbreaking", "mending"),
                new Preset("Ultimate Fishing Rod", "Fast fish, good treasure", "luck_of_the_sea", "lure", "unbreaking", "mending"),
                new Preset("Ultimate Mace", "Huge smash damage", "density", "breach", "wind_burst", "fire_aspect", "unbreaking", "mending"));
    }
}
