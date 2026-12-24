package dev.effectmenu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Server rules, saved in config/effectmenu-server.json and editable in game by operators. */
public final class ServerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static ServerConfig INSTANCE = new ServerConfig();

    /** "creative" (players in creative mode), "everyone" or "operators". The singleplayer owner and operators can always use it. */
    public String whoCanUse = "creative";
    public boolean allowHarmful = true;
    public boolean allowInfinite = true;
    /** Longest effect in seconds for non-operators. 0 = no limit. */
    public int maxSeconds = 0;
    /** Highest level for non-operators (1 to 255). */
    public int maxLevel = 255;
    /** Effect ids ("minecraft:levitation") or whole mods ("somemod:*") that non-operators can't use. */
    public List<String> blacklist = new ArrayList<>();
    /** If not empty, non-operators can only use these effects. */
    public List<String> whitelist = new ArrayList<>();
    public boolean logActions = false;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("effectmenu-server.json"); }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                ServerConfig c = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), ServerConfig.class);
                if (c != null) INSTANCE = c.sanitized();
            } else {
                save();
            }
        } catch (Exception e) {
            System.err.println("[Effect Menu] Couldn't read server config, using defaults: " + e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(INSTANCE), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Effect Menu] Couldn't save server config: " + e);
        }
    }

    public String toJson() { return GSON.toJson(this); }

    public static ServerConfig fromJson(String json) { return GSON.fromJson(json, ServerConfig.class).sanitized(); }

    public ServerConfig sanitized() {
        if (blacklist == null) blacklist = new ArrayList<>();
        if (whitelist == null) whitelist = new ArrayList<>();
        if (!"everyone".equals(whoCanUse) && !"operators".equals(whoCanUse)) whoCanUse = "creative";
        maxSeconds = Math.max(0, maxSeconds);
        maxLevel = Math.max(1, Math.min(255, maxLevel));
        return this;
    }

    private static boolean matches(List<String> list, Identifier id) {
        for (String raw : list) {
            String s = raw.trim().toLowerCase(Locale.ROOT);
            if (s.isEmpty()) continue;
            if (s.endsWith(":*") && id.getNamespace().equals(s.substring(0, s.length() - 2))) return true;
            if (!s.contains(":")) s = "minecraft:" + s;
            if (id.toString().equals(s)) return true;
        }
        return false;
    }

    /** Null if non-operators may use this effect, otherwise the reason. */
    public String checkEffect(Identifier id) {
        if (matches(blacklist, id)) return id + " is blocked on this server.";
        boolean anyWhite = whitelist.stream().anyMatch(s -> !s.isBlank());
        if (anyWhite && !matches(whitelist, id)) return id + " isn't on this server's allowed list.";
        return null;
    }
}
