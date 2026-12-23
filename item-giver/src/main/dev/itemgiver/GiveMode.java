package dev.itemgiver;

/** Where given items go. */
public enum GiveMode {
    INVENTORY("Inventory"),
    DROP("Drop at feet"),
    HAND("Into hand"),
    ENDER("Ender chest");

    public final String label;

    GiveMode(String label) { this.label = label; }

    public GiveMode next() { return values()[(ordinal() + 1) % values().length]; }

    public static GiveMode byId(int id) {
        GiveMode[] v = values();
        return id >= 0 && id < v.length ? v[id] : INVENTORY;
    }
}
