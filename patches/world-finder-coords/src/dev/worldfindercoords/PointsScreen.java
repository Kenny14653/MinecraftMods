package dev.worldfindercoords;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The list of saved waypoints: nearest first, then other dimensions by name. */
public final class PointsScreen extends Screen {
    private static final int ROW = 26, TRACK = 52, MAP = 32, EDIT = 32;
    private final Screen parent;
    private List<Point> rows = new ArrayList<>();
    private int left, w, top, bottom;
    private double scroll;

    public PointsScreen(Screen parent) {
        super(Component.literal("Waypoints"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        w = Math.min(380, width - 16);
        left = (width - w) / 2;
        top = 46;
        bottom = height - 10;
        int bw = (w - 8) / 3;
        String key = MapPoints.keyName();
        Button add = addRenderableWidget(Button.builder(Component.literal("Add where I am"), b -> minecraft.gui.setScreen(new PointEditScreen(this, null, Points.here())))
                .bounds(left, 22, bw, 18)
                .tooltip(Tooltip.create(Component.literal("Save the spot you're standing on." + (key == null ? "" : "\nYou can also press " + key + " while playing.")))).build());
        add.active = minecraft.player != null;
        addRenderableWidget(Button.builder(showLabel(), b -> {
            CoordsClient.showPoints = !CoordsClient.showPoints;
            CoordsClient.save();
            b.setMessage(showLabel());
        }).bounds(left + bw + 4, 22, bw, 18).tooltip(Tooltip.create(Component.literal("Show or hide your waypoints on the map"))).build());
        addRenderableWidget(Button.builder(Component.literal("Back to map"), b -> onClose()).bounds(left + 2 * (bw + 4), 22, bw, 18).build());
        rows = new ArrayList<>(Points.all());
        rows.sort(Comparator.comparingLong((Point p) -> { long d = Points.distance(p); return d < 0 ? Long.MAX_VALUE : d; })
                .thenComparing(p -> p.name, String.CASE_INSENSITIVE_ORDER));
        clampScroll();
    }

    private static Component showLabel() { return Component.literal("On map: " + (CoordsClient.showPoints ? "On" : "Off")); }

    private void clampScroll() { scroll = Math.max(0, Math.min(scroll, rows.size() * ROW - (bottom - top))); }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= dy * ROW;
        clampScroll();
        return true;
    }

    private int editX() { return left + w - EDIT - 4; }
    private int mapX() { return editX() - MAP - 3; }
    private int trackX() { return mapX() - TRACK - 3; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0 && my >= top && my < bottom && mx >= left && mx < left + w) {
            int i = (int) ((my - top + scroll) / ROW);
            if (i >= 0 && i < rows.size()) {
                Point p = rows.get(i);
                if (mx >= editX()) minecraft.gui.setScreen(new PointEditScreen(this, p, p.copy()));
                else if (mx >= mapX()) { if (MapPoints.onVanillaMap(p)) MapPoints.showOnMap(parent, p); }
                else if (mx >= trackX()) { if (CoordsClient.isTracking(p)) CoordsClient.untrack(); else CoordsClient.track(p); }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int bw, String label, boolean hover, int color) {
        g.fill(x, y, x + bw, y + 16, hover ? 0xFF4A4F99 : 0xFF2B3040);
        g.centeredText(font, label, x + bw / 2, y + 4, color);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0xD9101218);
        super.extractRenderState(g, mx, my, partial);
        g.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
        if (rows.isEmpty()) {
            g.centeredText(font, "No waypoints in this world yet.", width / 2, top + 24, 0xFFFFFFFF);
            g.centeredText(font, "Press \"Add where I am\", or right-click the map and pick Waypoint.", width / 2, top + 38, 0xFFAAAAAA);
            return;
        }
        g.enableScissor(left, top, left + w, bottom);
        for (int i = 0; i < rows.size(); i++) {
            int y = (int) (top + i * ROW - scroll);
            if (y + ROW <= top || y >= bottom) continue;
            Point p = rows.get(i);
            boolean in = my >= top && my < bottom && my >= y && my < y + ROW;
            g.fill(left, y, left + w, y + ROW - 2, 0xFF1B1F2A);
            PointIcon.draw(g, font, p.name, p.icon, p.color, left + 14, y + 12, false);
            int tw = trackX() - left - 32;
            g.text(font, font.plainSubstrByWidth(p.name, tw), left + 28, y + 3, 0xFFFFFFFF);
            long d = Points.distance(p);
            String where = p.x + " / " + p.y + " / " + p.z + "  " + (d >= 0 ? d + " blocks" : CoordsClient.prettify(p.dimension));
            g.text(font, font.plainSubstrByWidth(where, tw), left + 28, y + 13, 0xFFAAAAAA);
            boolean tracking = CoordsClient.isTracking(p);
            button(g, trackX(), y + 4, TRACK, tracking ? "Tracking" : "Track", in && mx >= trackX() && mx < mapX() - 3, tracking ? 0xFF7CFF7C : 0xFFFFFFFF);
            button(g, mapX(), y + 4, MAP, "Map", in && mx >= mapX() && mx < editX() - 3, MapPoints.onVanillaMap(p) ? 0xFFFFFFFF : 0xFF707070);
            button(g, editX(), y + 4, EDIT, "Edit", in && mx >= editX() && mx < left + w, 0xFFFFFFFF);
        }
        g.disableScissor();
    }
}
