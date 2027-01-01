package dev.worldfindercoords;

/** One saved waypoint. */
public final class Point {
    public String name = "Waypoint";
    public int x, y, z;
    public String dimension = "minecraft:overworld";
    /** Color, 0xRRGGBB. */
    public int color = Points.COLORS[0];
    /** Item id shown as the icon, or empty for a colored square with the first letter. */
    public String icon = "";

    public Point() {}

    public Point(String name, int x, int y, int z, String dimension) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dimension = dimension;
    }

    public Point copy() {
        Point p = new Point(name, x, y, z, dimension);
        p.color = color;
        p.icon = icon;
        return p;
    }
}
