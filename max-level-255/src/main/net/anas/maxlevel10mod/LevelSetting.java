package net.anas.maxlevel10mod;

/**
 * The max level. Max Enchant sets it with Shift+J (through a system property, so neither mod needs the other).
 * Without Max Enchant it stays 255.
 */
public final class LevelSetting {
    public static final String PROPERTY = "maxlevel.level";
    /** Levels above this are stored fine, but Multishot fires 2 arrows per level, so it stays at 255 to avoid crashes. */
    public static final int MULTISHOT_CAP = 255;
    private static String lastText;
    private static int lastValue = 255;

    private LevelSetting() {}

    public static int get() {
        String s = System.getProperty(PROPERTY);
        if (s == null) return 255;
        if (!s.equals(lastText)) {
            int v;
            try { v = Integer.parseInt(s.trim()); } catch (NumberFormatException e) { v = 255; }
            lastValue = Math.max(1, v);
            lastText = s;
        }
        return lastValue;
    }
}
