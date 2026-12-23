package dev.itemgiver;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Shapes the build tools can make. Pos 1 is the center for spheres and cylinders. */
public enum BuildShape {
    FILL("Fill box", true), HOLLOW("Hollow box", true), WALLS("Walls", true), LINE("Line", true),
    SPHERE("Sphere", false), HOLLOW_SPHERE("Hollow sphere", false), CYLINDER("Cylinder", false),
    HOLLOW_CYLINDER("Hollow cylinder", false), REPLACE("Replace in box", true), CLEAR("Clear box (air)", true);

    public final String label;
    public final boolean usesBox;

    BuildShape(String label, boolean usesBox) { this.label = label; this.usesBox = usesBox; }

    public BuildShape next() { return values()[(ordinal() + 1) % values().length]; }

    public static BuildShape byId(int id) {
        BuildShape[] v = values();
        return id >= 0 && id < v.length ? v[id] : FILL;
    }

    /** Rough block count without building the list, so the client can show it and the server can refuse early. */
    public long estimate(BlockPos a, BlockPos b, int r, int h) {
        long dx = Math.abs(a.getX() - b.getX()) + 1L, dy = Math.abs(a.getY() - b.getY()) + 1L, dz = Math.abs(a.getZ() - b.getZ()) + 1L;
        r = Math.max(0, r);
        h = Math.max(1, h);
        return switch (this) {
            case FILL, REPLACE, CLEAR -> dx * dy * dz;
            case HOLLOW -> dx * dy * dz - Math.max(0, dx - 2) * Math.max(0, dy - 2) * Math.max(0, dz - 2);
            case WALLS -> dy * Math.max(1, 2 * dx + 2 * dz - 4);
            case LINE -> Math.max(dx, Math.max(dy, dz));
            case SPHERE -> (long) (4.0 / 3.0 * Math.PI * Math.pow(r + 0.5, 3));
            case HOLLOW_SPHERE -> (long) (4.0 * Math.PI * Math.pow(r + 0.5, 2));
            case CYLINDER -> (long) (Math.PI * Math.pow(r + 0.5, 2)) * h;
            case HOLLOW_CYLINDER -> (long) (2 * Math.PI * (r + 0.5)) * h;
        };
    }

    public List<BlockPos> positions(BlockPos a, BlockPos b, int r, int h) {
        List<BlockPos> out = new ArrayList<>();
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX());
        int y0 = Math.min(a.getY(), b.getY()), y1 = Math.max(a.getY(), b.getY());
        int z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        r = Math.max(0, r);
        h = Math.max(1, h);
        switch (this) {
            case FILL, REPLACE, CLEAR -> {
                for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) out.add(new BlockPos(x, y, z));
            }
            case HOLLOW, WALLS -> {
                boolean walls = this == WALLS;
                for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
                    boolean side = x == x0 || x == x1 || z == z0 || z == z1;
                    if (side || (!walls && (y == y0 || y == y1))) out.add(new BlockPos(x, y, z));
                }
            }
            case LINE -> {
                int n = (int) Math.max(Math.abs(b.getX() - a.getX()), Math.max(Math.abs(b.getY() - a.getY()), Math.abs(b.getZ() - a.getZ())));
                for (int i = 0; i <= n; i++) {
                    double t = n == 0 ? 0 : (double) i / n;
                    out.add(new BlockPos((int) Math.round(a.getX() + (b.getX() - a.getX()) * t),
                            (int) Math.round(a.getY() + (b.getY() - a.getY()) * t),
                            (int) Math.round(a.getZ() + (b.getZ() - a.getZ()) * t)));
                }
            }
            case SPHERE, HOLLOW_SPHERE -> {
                double outer = (r + 0.5) * (r + 0.5), inner = (r - 0.5) * (r - 0.5);
                for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) {
                    double d = x * x + y * y + z * z;
                    if (d > outer) continue;
                    if (this == HOLLOW_SPHERE && d < inner && r > 0) continue;
                    out.add(a.offset(x, y, z));
                }
            }
            case CYLINDER, HOLLOW_CYLINDER -> {
                double outer = (r + 0.5) * (r + 0.5), inner = (r - 0.5) * (r - 0.5);
                for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                    double d = x * x + z * z;
                    if (d > outer) continue;
                    if (this == HOLLOW_CYLINDER && d < inner && r > 0) continue;
                    for (int y = 0; y < h; y++) out.add(a.offset(x, y, z));
                }
            }
        }
        return out;
    }
}
