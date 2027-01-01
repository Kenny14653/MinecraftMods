package dev.worldfindercoords;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * The saved waypoints of the world you're in. Singleplayer worlds keep them in the world's own folder
 * (worldfinder-points.json), so they're copied, backed up and deleted together with the world.
 * Servers get a file each in config/worldfinder-points.
 */
public final class Points {
    static final int[] COLORS = {0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x5599FF, 0xFF77FF, 0xFFFFFF};
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static Path loadedFrom;
    private static List<Point> points = new ArrayList<>();
    /** True if the file exists but couldn't be read: then it's kept as a .broken copy before saving over it. */
    private static boolean unreadable;

    private Points() {}

    private static Path file() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
            return mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).resolve("worldfinder-points.json").normalize();
        }
        String name = mc.getCurrentServer() == null ? "server" : mc.getCurrentServer().ip;
        return FabricLoader.getInstance().getConfigDir().resolve("worldfinder-points").resolve(name.replaceAll("[^A-Za-z0-9._-]", "_") + ".json");
    }

    /** The waypoints of the current world. Change the list, then call save(). */
    public static List<Point> all() {
        Path f = file();
        if (!f.equals(loadedFrom)) {
            loadedFrom = f;
            points = read(f);
        }
        return points;
    }

    /** Forget the loaded list, so the next world reads its own file. */
    static void unload() {
        loadedFrom = null;
        points = new ArrayList<>();
    }

    static List<Point> read(Path f) {
        unreadable = false;
        List<Point> out = new ArrayList<>();
        if (!Files.exists(f)) return out;
        try {
            List<Point> l = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), new TypeToken<ArrayList<Point>>() {}.getType());
            if (l != null) for (Point p : l) {
                if (p == null) continue;
                if (p.name == null || p.name.isBlank()) p.name = "Waypoint";
                if (p.dimension == null) p.dimension = "minecraft:overworld";
                if (p.icon == null) p.icon = "";
                out.add(p);
            }
        } catch (Exception e) {
            unreadable = true;
            System.err.println("[World Finder waypoints] Couldn't read " + f + ": " + e);
        }
        return out;
    }

    /** Returns false if saving failed. */
    public static boolean save() {
        return write(file(), all());
    }

    static boolean write(Path f, List<Point> list) {
        try {
            Files.createDirectories(f.getParent());
            if (unreadable && Files.exists(f)) {
                Files.copy(f, f.resolveSibling(f.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                unreadable = false;
            }
            Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(list), StandardCharsets.UTF_8);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (Exception e) {
            System.err.println("[World Finder waypoints] Couldn't save " + f + ": " + e);
            return false;
        }
    }

    static String currentDimension() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? "minecraft:overworld" : mc.level.dimension().identifier().toString();
    }

    /** A new waypoint where the player stands. */
    static Point here() {
        Minecraft mc = Minecraft.getInstance();
        Point p = new Point("Waypoint " + (all().size() + 1), mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ(), currentDimension());
        p.color = nextColor();
        return p;
    }

    static int nextColor() { return COLORS[all().size() % COLORS.length]; }

    /** Blocks away on the map, or -1 if it's in another dimension. */
    static long distance(Point p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !p.dimension.equals(currentDimension())) return -1;
        return Math.round(Math.hypot(p.x + 0.5 - mc.player.getX(), p.z + 0.5 - mc.player.getZ()));
    }
}
