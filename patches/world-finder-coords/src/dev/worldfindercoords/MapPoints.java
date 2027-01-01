package dev.worldfindercoords;

import com.mojang.blaze3d.platform.InputConstants;
import fr.asashiin.worldfinder.api.waypoint.WaypointProvider;
import fr.asashiin.worldfinder.api.waypoint.WaypointRequest;
import fr.asashiin.worldfinder.api.waypoint.WorldFinderWaypoints;
import fr.asashiin.worldfinder.api.world.WorldDimension;
import fr.asashiin.worldfinder.common.map.MapViewport;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Puts your saved waypoints on World Finder's map: the Waypoints button, right-click > Waypoint, and the icons. */
final class MapPoints {
    private static KeyMapping saveKey;
    /** The map screen to return to and the waypoint to name, opened on the next tick. */
    private static Screen pendingParent;
    private static Point pendingPoint;

    private MapPoints() {}

    static void register() {
        saveKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.worldfinder.save_point", InputConstants.Type.KEYSYM, 85 /* U */, KeyMapping.Category.MISC));

        // World Finder's own "Waypoint" entry in the right-click menu uses this.
        WorldFinderWaypoints.registerOwned(new WaypointProvider() {
            @Override public String id() { return "worldfinder:saved_points"; }
            @Override public String displayName() { return "My waypoints"; }
            @Override public boolean createWaypoint(WaypointRequest r) {
                String name = r.name().startsWith("WF ") ? r.name().substring(3) : r.name();
                pendingPoint = new Point(name, r.blockX(), r.blockY(), r.blockZ(), dimensionId(r.dimension()));
                pendingPoint.color = Points.nextColor();
                pendingParent = Minecraft.getInstance().gui.screen();
                return true;
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (pendingPoint != null) {
                Point p = pendingPoint;
                Screen parent = pendingParent;
                pendingPoint = null;
                pendingParent = null;
                if (mc.player != null && mc.gui.screen() == parent) {
                    Map.clearFeedback(parent);
                    mc.gui.setScreen(new PointEditScreen(parent, null, p));
                }
            }
            while (saveKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) mc.gui.setScreen(new PointEditScreen(null, null, Points.here()));
            }
        });
        ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> mc.execute(Points::unload));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(Points::unload));
    }

    static String keyName() { return saveKey == null || saveKey.isUnbound() ? null : saveKey.getTranslatedKeyMessage().getString(); }

    /** Called each time World Finder's screen is laid out. */
    static void attach(Screen screen, int width) {
        Font font = Screens.getFont(screen);
        int margin = width < 400 ? 8 : 12;
        Screens.getWidgets(screen).add(Button.builder(Component.literal("Waypoints"), b -> Minecraft.getInstance().gui.setScreen(new PointsScreen(screen)))
                .bounds(margin, 2, font.width("Waypoints") + 12, 16)
                .tooltip(Tooltip.create(Component.literal("Your saved places: home, caves, anything.\nRight-click the map and pick Waypoint to save a spot."))).build());
        if (!Map.ready()) return;
        // Drawn by the widget while a World Finder menu is open (so the menu stays on top), otherwise above everything.
        Screens.getWidgets(screen).add(new Layer(screen));
        ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
            Map m = Map.of(s);
            if (m == null || m.menuOpen) return;
            Point over = hovered(m, mx, my);
            if (over == null && m.overStructure(mx, my)) return;
            g.nextStratum();
            draw(m, g, font, over);
            if (over != null) drawTooltip(g, font, over, mx, my, s.width);
        });
        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
            Map m = Map.of(s);
            if (m == null || m.menuOpen || event.button() != 0 && event.button() != 1) return true;
            Point p = hovered(m, event.x(), event.y());
            if (p == null) return true;
            if (event.button() == 0) m.center(p.x, p.z);
            else Minecraft.getInstance().gui.setScreen(new PointEditScreen(s, p, p.copy()));
            return false;
        });
    }

    /** Saves a new waypoint (saved == null) or the changes to one. */
    static boolean put(Point saved, Point draft, boolean track) {
        List<Point> all = Points.all();
        boolean tracked = track || saved != null && CoordsClient.isTracking(saved);
        if (saved == null) {
            all.add(draft);
        } else {
            saved.name = draft.name;
            saved.x = draft.x;
            saved.y = draft.y;
            saved.z = draft.z;
            saved.dimension = draft.dimension;
            saved.color = draft.color;
            saved.icon = draft.icon;
        }
        boolean ok = Points.save();
        if (!ok && saved == null) all.remove(draft);
        if (ok && tracked) CoordsClient.track(draft);
        return ok;
    }

    static void delete(Point p) {
        if (CoordsClient.isTracking(p)) CoordsClient.untrack();
        Points.all().remove(p);
        Points.save();
    }

    /** Opens World Finder's map centered on a waypoint. */
    static void showOnMap(Screen mapScreen, Point p) {
        Minecraft.getInstance().gui.setScreen(mapScreen);
        Map m = Map.of(mapScreen);
        if (m == null) return;
        if (!p.dimension.equals(m.dimension)) {
            String label = switch (p.dimension) {
                case "minecraft:the_nether" -> "Nether";
                case "minecraft:the_end" -> "End";
                default -> "Overworld";
            };
            // World Finder's own button also switches its filters and layers.
            for (AbstractWidget w : Screens.getWidgets(mapScreen)) {
                if (w instanceof Button b && b.getMessage().getString().equals(label)) { b.onPress(new KeyEvent(257, 0, 0)); break; }
            }
            m = Map.of(mapScreen);
        }
        if (m != null) m.center(p.x, p.z);
    }

    static boolean onVanillaMap(Point p) {
        return p.dimension.equals("minecraft:overworld") || p.dimension.equals("minecraft:the_nether") || p.dimension.equals("minecraft:the_end");
    }

    private static String dimensionId(WorldDimension d) {
        return switch (d) {
            case NETHER -> "minecraft:the_nether";
            case END -> "minecraft:the_end";
            default -> "minecraft:overworld";
        };
    }

    // ---------- drawing ----------

    private static List<Point> visible(Map m) {
        List<Point> out = new ArrayList<>();
        if (!CoordsClient.showPoints) return out;
        for (Point p : Points.all()) {
            if (!p.dimension.equals(m.dimension)) continue;
            double sx = m.screenX(p.x + 0.5), sy = m.screenY(p.z + 0.5);
            if (sx >= m.left + 4 && sx < m.left + m.width - 4 && sy >= m.top + 4 && sy < m.top + m.height - 4) out.add(p);
        }
        return out;
    }

    private static Point hovered(Map m, double mx, double my) {
        if (mx < m.left || mx >= m.left + m.width || my < m.top || my >= m.top + m.height) return null;
        Point found = null;
        for (Point p : visible(m)) {
            if (Math.abs(mx - m.screenX(p.x + 0.5)) <= 9 && Math.abs(my - m.screenY(p.z + 0.5)) <= 9) found = p;
        }
        return found;
    }

    private static void draw(Map m, GuiGraphicsExtractor g, Font font, Point over) {
        List<Point> list = visible(m);
        if (list.isEmpty()) return;
        g.enableScissor(m.left, m.top, m.left + m.width, m.top + m.height);
        try {
            for (Point p : list) {
                int x = (int) Math.round(m.screenX(p.x + 0.5)), y = (int) Math.round(m.screenY(p.z + 0.5));
                PointIcon.draw(g, font, p.name, p.icon, p.color, x, y, p == over);
                // With a lot of waypoints in view only the one under the mouse shows its name.
                if (list.size() <= 30 || p == over) {
                    String n = font.plainSubstrByWidth(p.name, 110);
                    int w = font.width(n), ty = y + (p.icon.isEmpty() ? 9 : 12);
                    g.fill(x - w / 2 - 2, ty - 1, x - w / 2 + w + 2, ty + 9, 0xA0000000);
                    g.text(font, n, x - w / 2, ty, 0xFFFFFFFF, false);
                }
            }
        } finally {
            g.disableScissor();
        }
    }

    private static void drawTooltip(GuiGraphicsExtractor g, Font font, Point p, int mx, int my, int screenWidth) {
        List<String> lines = new ArrayList<>();
        lines.add(p.name);
        lines.add("X " + p.x + "  Y " + p.y + "  Z " + p.z);
        long d = Points.distance(p);
        if (d >= 0) lines.add(d + " blocks away");
        lines.add("Left click: center");
        lines.add("Right click: edit, track, delete");
        int w = 10;
        for (String l : lines) w = Math.max(w, font.width(l) + 10);
        int h = lines.size() * 10 + 6, x = mx + 12, y = my - h - 6;
        if (x + w > screenWidth - 4) x = mx - w - 12;
        if (y < 4) y = my + 14;
        g.nextStratum();
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF505050);
        g.fill(x, y, x + w, y + h, 0xF0101010);
        for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x + 5, y + 4 + i * 10, i == 0 ? 0xFF000000 | p.color : 0xFFBFBFBF, false);
    }

    /** An invisible, unclickable widget that draws the waypoints under World Finder's menus. */
    private static final class Layer extends AbstractWidget {
        private final Screen screen;

        Layer(Screen screen) {
            super(0, 0, 1, 1, Component.empty());
            this.screen = screen;
            active = false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
            Map m = Map.of(screen);
            if (m != null && (m.menuOpen || hovered(m, mx, my) == null && m.overStructure(mx, my))) draw(m, g, Screens.getFont(screen), null);
        }

        @Override public boolean isMouseOver(double x, double y) { return false; }
        @Override protected void updateWidgetNarration(NarrationElementOutput out) { }
    }

    // ---------- reading World Finder's map ----------

    /** Where World Finder's map is and what it shows. World Finder keeps these private, so they're read by reflection. */
    static final class Map {
        private static Field viewport, dimensionField, mapLeft, mapTop, mapWidth, mapHeight, menu, cluster, feedback;
        private static Method markerAt, clusterAt;
        private static boolean ready;

        static {
            try {
                Class<?> c = Class.forName("fr.asashiin.worldfinder.client.WorldFinderScreen", false, MapPoints.class.getClassLoader());
                viewport = field(c, "viewport");
                dimensionField = field(c, "dimension");
                mapLeft = field(c, "mapLeft");
                mapTop = field(c, "mapTop");
                mapWidth = field(c, "mapWidth");
                mapHeight = field(c, "mapHeight");
                menu = field(c, "locationContextMenu");
                cluster = field(c, "structureClusterMenu");
                feedback = field(c, "actionFeedbackUntil");
                markerAt = c.getDeclaredMethod("structureMarkerAt", double.class, double.class);
                markerAt.setAccessible(true);
                clusterAt = c.getDeclaredMethod("structureClusterAt", double.class, double.class);
                clusterAt.setAccessible(true);
                ready = true;
            } catch (Throwable t) {
                System.err.println("[World Finder waypoints] Can't draw on the map (the waypoint list still works): " + t);
            }
        }

        final Screen screen;
        final int left, top, width, height;
        final String dimension;
        final boolean menuOpen;
        private final MapViewport view;

        private Map(Screen s) throws IllegalAccessException {
            screen = s;
            left = mapLeft.getInt(s);
            top = mapTop.getInt(s);
            width = mapWidth.getInt(s);
            height = mapHeight.getInt(s);
            dimension = dimensionId((WorldDimension) dimensionField.get(s));
            menuOpen = menu.get(s) != null || cluster.get(s) != null;
            view = (MapViewport) viewport.get(s);
        }

        private static Field field(Class<?> c, String name) throws NoSuchFieldException {
            Field f = c.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        }

        static boolean ready() { return ready; }

        static Map of(Screen s) {
            if (!ready || s == null || !viewport.getDeclaringClass().isInstance(s)) return null;
            try {
                return new Map(s);
            } catch (Exception e) {
                return null;
            }
        }

        static void clearFeedback(Screen s) {
            try {
                if (ready && viewport.getDeclaringClass().isInstance(s)) feedback.setLong(s, 0L);
            } catch (Exception ignored) {
            }
        }

        double screenX(double blockX) { return left + width * 0.5 + (blockX - view.centerX()) / view.blocksPerPixel(); }
        double screenY(double blockZ) { return top + height * 0.5 + (blockZ - view.centerZ()) / view.blocksPerPixel(); }

        boolean overStructure(double mx, double my) {
            try {
                return markerAt.invoke(screen, mx, my) != null || clusterAt.invoke(screen, mx, my) != null;
            } catch (Exception e) {
                return false;
            }
        }

        void center(int x, int z) {
            try {
                viewport.set(screen, new MapViewport(x + 0.5, z + 0.5, view.blocksPerPixel()));
            } catch (Exception ignored) {
            }
        }
    }
}
