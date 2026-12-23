package dev.itemgiver;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Server rules, saved in config/itemgiver-server.json. Editable in game by operators (Admin page). */
public final class ServerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static ServerConfig INSTANCE = new ServerConfig();

    /** "operators" or "everyone". The singleplayer world owner can always use everything. */
    public String whoCanUse = "operators";
    public boolean allowHiddenBlocks = true;
    public boolean allowGiveToOthers = true;
    public boolean allowMobSpawning = true;
    public boolean allowBuildTools = true;
    public boolean allowInventoryTools = true;
    public boolean logActions = false;
    public int maxAmount = 2304;
    public int maxSpawnCount = 100;
    public int maxBuildVolume = 1000000;
    /** Item ids ("minecraft:tnt") or whole mods ("somemod:*") nobody can get. */
    public List<String> blacklist = new ArrayList<>();
    /** If not empty, only these items/mods can be given. */
    public List<String> whitelist = new ArrayList<>();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("itemgiver-server.json");
    }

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
            System.err.println("[Item Giver] Couldn't read server config, using defaults: " + e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(INSTANCE), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Item Giver] Couldn't save server config: " + e);
        }
    }

    public String toJson() { return GSON.toJson(this); }

    public static ServerConfig fromJson(String json) { return GSON.fromJson(json, ServerConfig.class).sanitized(); }

    private ServerConfig sanitized() {
        if (blacklist == null) blacklist = new ArrayList<>();
        if (whitelist == null) whitelist = new ArrayList<>();
        if (!"everyone".equals(whoCanUse)) whoCanUse = "operators";
        maxAmount = Math.max(1, Math.min(64 * 36, maxAmount));
        maxSpawnCount = Math.max(1, Math.min(1000, maxSpawnCount));
        maxBuildVolume = Math.max(1, Math.min(10_000_000, maxBuildVolume));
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

    private static boolean hasEntries(List<String> list) {
        for (String s : list) if (!s.isBlank()) return true;
        return false;
    }

    /** Null if allowed, otherwise the reason. */
    public String checkItem(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (stack.getItem() == ItemGiver.BLOCK_PLACER) {
            if (!allowHiddenBlocks) return "Hidden blocks are turned off on this server.";
            Block b = BlockPlacerItem.blockOf(stack);
            if (b != null) id = BuiltInRegistries.BLOCK.getKey(b);
        }
        if (matches(blacklist, id)) return id + " is blocked on this server.";
        if (hasEntries(whitelist) && !matches(whitelist, id)) return id + " isn't on this server's allowed list.";
        return null;
    }
}
