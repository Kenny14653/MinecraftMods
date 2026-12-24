package dev.effectmenu.client;

/** Colors for the menu, picked on the Look page. */
public final class Theme {
    public static final String[] NAMES = {"Dark", "Light", "Classic"};
    public static final String[] ACCENT_NAMES = {"Blue", "Purple", "Green", "Orange", "Red", "Teal"};
    private static final int[] ACCENTS = {0x406090, 0x7040A0, 0x3A8040, 0xC07020, 0xA03030, 0x208080};
    public static final String[] OPACITY_NAMES = {"40%", "60%", "75%", "90%"};
    private static final int[] OPACITY = {0x66, 0x99, 0xC0, 0xE6};

    private Theme() {}

    private static Config c() { return Config.get(); }

    public static int panel() {
        int a = OPACITY[Math.floorMod(c().opacity, OPACITY.length)] << 24;
        return switch (c().theme) {
            case 1 -> a | 0xE8E8E8;
            case 2 -> a | 0x8B8B8B;
            default -> a | 0x101010;
        };
    }

    public static int text() { return c().theme == 1 ? 0xFF202020 : 0xFFE8E8E8; }

    public static int dim() { return c().theme == 1 ? 0xFF606060 : c().theme == 2 ? 0xFF303030 : 0xFF9A9A9A; }

    public static int faint() { return c().theme == 1 ? 0xFF909090 : c().theme == 2 ? 0xFF505050 : 0xFF6A6A6A; }

    public static int accent() { return 0xC0000000 | ACCENTS[Math.floorMod(c().accent, ACCENTS.length)]; }

    public static int hover() { return c().theme == 1 ? 0x30000000 : 0x30FFFFFF; }

    public static int highlight() { return c().theme == 1 ? 0xFF6A4A00 : 0xFFFFFF80; }

    public static int link() { return c().theme == 1 ? 0xFF1050B0 : 0xFF80C0FF; }

    public static int row() { return c().compact ? 13 : 19; }

    public static int icon() { return c().compact ? 12 : 18; }
}
