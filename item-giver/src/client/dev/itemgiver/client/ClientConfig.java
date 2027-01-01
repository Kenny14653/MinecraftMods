package dev.itemgiver.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Favorites, recently given items and menu settings, saved in config/itemgiver.json. */
public final class ClientConfig {
    public static final int MAX_RECENT = 50;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final List<ItemStack> favorites = new ArrayList<>();
    public static final List<ItemStack> recent = new ArrayList<>();
    public static final List<String> searchHistory = new ArrayList<>();
    public static String lastCategory = "all";
    public static String lastSearch = "";
    public static String amount = "1";
    public static int sort = 0;
    public static int giveMode = 0;
    public static boolean closeAfterGive = false;
    public static boolean playSound = true;
    public static final List<Kit> kits = new ArrayList<>();
    public static boolean kitsInitialized = false;
    public static final List<JsonObject> spawnSetups = new ArrayList<>();
    public static String recipient = "";
    /** Order for the Inventory page and the Sort buttons in chests: 0 type, 1 name, 2 amount. */
    public static int invOrder = 0;
    /** Show Sort and Stack buttons inside chests and other storage. */
    public static boolean chestButtons = true;
    // Build tools
    public static net.minecraft.core.BlockPos pos1, pos2;
    public static int buildShape = 0, buildRadius = 5, buildHeight = 5;
    public static String buildBlock = "minecraft:stone", replaceBlock = "";
    // Random generator
    public static int randomLevels = 0;
    public static boolean randomNames = true;

    private static boolean loaded;
    private static JsonArray rawFavorites = new JsonArray();
    private static JsonArray rawRecent = new JsonArray();
    private static JsonArray rawKits = new JsonArray();
    private static Object decodedFor;

    private ClientConfig() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("itemgiver.json");
    }

    /** Reads settings once; item lists are decoded later, once a world's registries exist. */
    public static void load() {
        if (loaded) return;
        loaded = true;
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.has("lastCategory")) lastCategory = o.get("lastCategory").getAsString();
            if (o.has("lastSearch")) lastSearch = o.get("lastSearch").getAsString();
            if (o.has("amount")) amount = o.get("amount").getAsString();
            if (o.has("invOrder")) invOrder = Math.max(0, Math.min(2, o.get("invOrder").getAsInt()));
            if (o.has("chestButtons")) chestButtons = o.get("chestButtons").getAsBoolean();
            if (o.has("sort")) sort = o.get("sort").getAsInt();
            if (o.has("giveMode")) giveMode = o.get("giveMode").getAsInt();
            if (o.has("closeAfterGive")) closeAfterGive = o.get("closeAfterGive").getAsBoolean();
            if (o.has("playSound")) playSound = o.get("playSound").getAsBoolean();
            if (o.has("favorites")) rawFavorites = o.getAsJsonArray("favorites");
            if (o.has("recent")) rawRecent = o.getAsJsonArray("recent");
            if (o.has("kits")) rawKits = o.getAsJsonArray("kits");
            if (o.has("kitsInitialized")) kitsInitialized = o.get("kitsInitialized").getAsBoolean();
            if (o.has("spawnSetups")) for (JsonElement e : o.getAsJsonArray("spawnSetups")) spawnSetups.add(e.getAsJsonObject());
            if (o.has("buildShape")) buildShape = o.get("buildShape").getAsInt();
            if (o.has("buildRadius")) buildRadius = o.get("buildRadius").getAsInt();
            if (o.has("buildHeight")) buildHeight = o.get("buildHeight").getAsInt();
            if (o.has("buildBlock")) buildBlock = o.get("buildBlock").getAsString();
            if (o.has("replaceBlock")) replaceBlock = o.get("replaceBlock").getAsString();
            if (o.has("randomLevels")) randomLevels = o.get("randomLevels").getAsInt();
            if (o.has("randomNames")) randomNames = o.get("randomNames").getAsBoolean();
            if (o.has("searchHistory")) for (JsonElement e : o.getAsJsonArray("searchHistory")) searchHistory.add(e.getAsString());
        } catch (Exception e) {
            System.err.println("[Item Giver] Couldn't read config: " + e);
        }
    }

    private static DynamicOps<JsonElement> ops() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        HolderLookup.Provider p = mc.level.registryAccess();
        return p.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
    }

    /** Turns the saved item lists into stacks for the current world (items from missing mods are kept on disk). */
    public static void decodeItems() {
        load();
        Minecraft mc = Minecraft.getInstance();
        Object key = mc.level == null ? null : mc.level.registryAccess();
        if (key == null || key == decodedFor) return;
        DynamicOps<JsonElement> ops = ops();
        favorites.clear();
        recent.clear();
        for (JsonElement e : rawFavorites) ItemStack.CODEC.parse(ops, e).result().ifPresent(favorites::add);
        for (JsonElement e : rawRecent) ItemStack.CODEC.parse(ops, e).result().ifPresent(recent::add);
        kits.clear();
        for (JsonElement e : rawKits) {
            Kit k = kitFromJson(ops, e);
            if (k != null) kits.add(k);
        }
        if (!kitsInitialized) {
            kits.addAll(DefaultKits.create());
            kitsInitialized = true;
            decodedFor = key;
            save();
        }
        decodedFor = key;
    }

    public static void save() {
        try {
            DynamicOps<JsonElement> ops = ops();
            if (ops != null && decodedFor != null) {
                rawFavorites = encode(ops, favorites);
                rawRecent = encode(ops, recent);
                JsonArray ks = new JsonArray();
                for (Kit k : kits) ks.add(kitToJson(ops, k));
                rawKits = ks;
            }
            JsonObject o = new JsonObject();
            o.addProperty("lastCategory", lastCategory);
            o.addProperty("lastSearch", lastSearch);
            o.addProperty("amount", amount);
            o.addProperty("sort", sort);
            o.addProperty("invOrder", invOrder);
            o.addProperty("chestButtons", chestButtons);
            o.addProperty("giveMode", giveMode);
            o.addProperty("closeAfterGive", closeAfterGive);
            o.addProperty("playSound", playSound);
            o.add("favorites", rawFavorites);
            o.add("recent", rawRecent);
            o.add("kits", rawKits);
            o.addProperty("kitsInitialized", kitsInitialized);
            JsonArray su = new JsonArray();
            for (JsonObject j : spawnSetups) su.add(j);
            o.add("spawnSetups", su);
            o.addProperty("buildShape", buildShape);
            o.addProperty("buildRadius", buildRadius);
            o.addProperty("buildHeight", buildHeight);
            o.addProperty("buildBlock", buildBlock);
            o.addProperty("replaceBlock", replaceBlock);
            o.addProperty("randomLevels", randomLevels);
            o.addProperty("randomNames", randomNames);
            JsonArray h = new JsonArray();
            for (String s : searchHistory) h.add(s);
            o.add("searchHistory", h);
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(o), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[Item Giver] Couldn't save config: " + e);
        }
    }

    private static JsonArray encode(DynamicOps<JsonElement> ops, List<ItemStack> stacks) {
        JsonArray a = new JsonArray();
        for (ItemStack s : stacks) ItemStack.CODEC.encodeStart(ops, s.copyWithCount(1)).result().ifPresent(a::add);
        return a;
    }

    public static JsonObject kitToJson(DynamicOps<JsonElement> ops, Kit k) {
        JsonObject o = new JsonObject();
        o.addProperty("name", k.name);
        o.addProperty("icon", k.icon);
        JsonArray items = new JsonArray();
        for (ItemStack s : k.items) ItemStack.CODEC.encodeStart(ops, s).result().ifPresent(items::add);
        o.add("items", items);
        return o;
    }

    public static Kit kitFromJson(DynamicOps<JsonElement> ops, JsonElement e) {
        try {
            JsonObject o = e.getAsJsonObject();
            Kit k = new Kit(o.get("name").getAsString());
            if (o.has("icon")) k.icon = o.get("icon").getAsInt();
            for (JsonElement it : o.getAsJsonArray("items")) ItemStack.CODEC.parse(ops, it).result().ifPresent(k.items::add);
            return k;
        } catch (Exception ex) {
            return null;
        }
    }

    /** Registry-aware JSON ops for the current world, or null outside a world. */
    public static DynamicOps<JsonElement> jsonOps() { return ops(); }

    public static Path kitFolder() {
        return FabricLoader.getInstance().getConfigDir().resolve("itemgiver").resolve("kits");
    }

    public static int indexOf(List<ItemStack> list, ItemStack stack) {
        for (int i = 0; i < list.size(); i++) if (ItemStack.isSameItemSameComponents(list.get(i), stack)) return i;
        return -1;
    }

    public static boolean isFavorite(ItemStack stack) {
        return indexOf(favorites, stack) >= 0;
    }

    public static void toggleFavorite(ItemStack stack) {
        int i = indexOf(favorites, stack);
        if (i >= 0) favorites.remove(i); else favorites.add(stack.copyWithCount(1));
        save();
    }

    public static void addRecent(ItemStack stack) {
        int i = indexOf(recent, stack);
        if (i >= 0) recent.remove(i);
        recent.add(0, stack.copyWithCount(1));
        while (recent.size() > MAX_RECENT) recent.remove(recent.size() - 1);
    }

    public static void addSearch(String q) {
        q = q.trim();
        if (q.length() < 2) return;
        searchHistory.remove(q);
        searchHistory.add(0, q);
        while (searchHistory.size() > 10) searchHistory.remove(searchHistory.size() - 1);
    }
}
