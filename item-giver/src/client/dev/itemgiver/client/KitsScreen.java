package dev.itemgiver.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Kits and loadouts: named item sets you can give in one click, edit, duplicate, export and import. */
public class KitsScreen extends BaseScreen {
    private static final int SLOT = 18, LIST_W = 130, ROW = 18;
    private static int selected;

    private EditBox nameBox;
    private Button deleteButton;
    private long deleteArmedUntil;
    private int listScroll, gridX, gridY, cols, rows;

    public KitsScreen() { super("Item Giver: Kits"); }

    private Kit kit() {
        List<Kit> k = ClientConfig.kits;
        if (k.isEmpty()) return null;
        selected = Math.max(0, Math.min(selected, k.size() - 1));
        return k.get(selected);
    }

    @Override
    protected void init() {
        ClientConfig.load();
        ClientConfig.decodeItems();
        addNav(1);
        int bottom = height - 24;
        int lw = LIST_W;
        addRenderableWidget(Button.builder(Component.literal("Save my inventory"), b -> {
            Kit k = new Kit(uniqueName("My Inventory"));
            var inv = minecraft.player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) k.items.add(inv.getItem(i).copy());
            addKit(k, "Saved your inventory as " + k.name);
        }).bounds(6, bottom - 44, lw, 18).tooltip(Tooltip.create(Component.literal(
                "Make a new kit from everything you're carrying, armor included"))).build());
        addRenderableWidget(Button.builder(Component.literal("New empty kit"), b -> addKit(new Kit(uniqueName("New Kit")), "Created a new kit"))
                .bounds(6, bottom - 22, lw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Import"), b -> importKits())
                .bounds(6, bottom, lw, 18).tooltip(Tooltip.create(Component.literal(
                        "Load kits from " + ClientConfig.kitFolder() + " (put shared kit files there)"))).build());

        int rx = 6 + lw + 10, rw = width - rx - 8;
        Kit k = kit();
        nameBox = new EditBox(font, rx, 24, rw, 18, Component.literal("Kit name"));
        nameBox.setMaxLength(48);
        nameBox.setValue(k == null ? "" : k.name);
        nameBox.setResponder(s -> { Kit c = kit(); if (c != null && !s.isBlank()) { c.name = s.trim(); } });
        nameBox.setTooltip(Tooltip.create(Component.literal("Type here to rename the kit")));
        addRenderableWidget(nameBox);

        int bw = (rw - 4 * 3) / 5;
        int y = 46;
        addRenderableWidget(Button.builder(Component.literal("Give kit").withStyle(ChatFormatting.GREEN), b -> {
            Kit c = kit();
            if (c == null || c.items.isEmpty()) return;
            int n = 0;
            for (ItemStack s : c.items) if (Giver.give(s, s.getCount(), false)) n++;
            if (n > 0) toast("Gave " + c.name + " (" + n + " stacks)");
        }).bounds(rx, y, bw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Add items"), b -> {
            Kit c = kit();
            if (c != null) minecraft.gui.setScreen(new ItemGiverScreen(c, this));
        }).bounds(rx + (bw + 3), y, bw, 18).tooltip(Tooltip.create(Component.literal("Pick items from the item menu to add to this kit"))).build());
        addRenderableWidget(Button.builder(Component.literal("Duplicate"), b -> {
            Kit c = kit();
            if (c != null) addKit(c.copy(uniqueName(c.name + " copy")), "Duplicated " + c.name);
        }).bounds(rx + 2 * (bw + 3), y, bw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Export"), b -> exportKit())
                .bounds(rx + 3 * (bw + 3), y, bw, 18).tooltip(Tooltip.create(Component.literal(
                        "Save this kit as a file you can share. Others put it in their kits folder and press Import."))).build());
        deleteButton = addRenderableWidget(Button.builder(Component.literal("Delete"), b -> {
            Kit c = kit();
            if (c == null) return;
            if (System.currentTimeMillis() < deleteArmedUntil) {
                ClientConfig.kits.remove(c);
                ClientConfig.save();
                toast("Deleted " + c.name);
                rebuildWidgets();
            } else {
                deleteArmedUntil = System.currentTimeMillis() + 3000;
                b.setMessage(Component.literal("Sure?").withStyle(ChatFormatting.RED));
            }
        }).bounds(rx + 4 * (bw + 3), y, rw - 4 * (bw + 3), 18).build());

        gridX = rx;
        gridY = 70;
        cols = Math.max(1, rw / SLOT);
        rows = Math.max(1, (height - gridY - 30) / SLOT);
    }

    private String uniqueName(String base) {
        String n = base;
        int i = 2;
        while (true) {
            final String t = n;
            if (ClientConfig.kits.stream().noneMatch(k -> k.name.equalsIgnoreCase(t))) return n;
            n = base + " " + i++;
        }
    }

    private void addKit(Kit k, String msg) {
        ClientConfig.kits.add(k);
        selected = ClientConfig.kits.size() - 1;
        ClientConfig.save();
        toast(msg);
        rebuildWidgets();
    }

    private void exportKit() {
        Kit k = kit();
        DynamicOps<JsonElement> ops = ClientConfig.jsonOps();
        if (k == null || ops == null) return;
        try {
            Path dir = ClientConfig.kitFolder();
            Files.createDirectories(dir);
            String file = k.name.replaceAll("[^A-Za-z0-9 _-]", "_").trim() + ".json";
            Files.writeString(dir.resolve(file), new GsonBuilder().setPrettyPrinting().create().toJson(ClientConfig.kitToJson(ops, k)),
                    StandardCharsets.UTF_8);
            toast("Exported to config/itemgiver/kits/" + file);
        } catch (Exception e) {
            toast("Export failed: " + e.getMessage());
        }
    }

    private void importKits() {
        DynamicOps<JsonElement> ops = ClientConfig.jsonOps();
        if (ops == null) return;
        Path dir = ClientConfig.kitFolder();
        int added = 0, skipped = 0;
        try {
            Files.createDirectories(dir);
            List<Path> files;
            try (Stream<Path> st = Files.list(dir)) { files = st.filter(p -> p.toString().endsWith(".json")).sorted().toList(); }
            for (Path f : files) {
                JsonElement root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
                List<JsonElement> list = new ArrayList<>();
                if (root.isJsonArray()) root.getAsJsonArray().forEach(list::add); else list.add(root);
                for (JsonElement e : list) {
                    Kit k = ClientConfig.kitFromJson(ops, e);
                    if (k == null) continue;
                    if (ClientConfig.kits.stream().anyMatch(x -> x.name.equalsIgnoreCase(k.name))) { skipped++; continue; }
                    ClientConfig.kits.add(k);
                    added++;
                }
            }
        } catch (Exception e) {
            toast("Import failed: " + e.getMessage());
            return;
        }
        ClientConfig.save();
        toast(added == 0 && skipped == 0 ? "No kit files in config/itemgiver/kits"
                : "Imported " + added + " kits" + (skipped > 0 ? " (" + skipped + " already here)" : ""));
        rebuildWidgets();
    }

    private int listRows() { return Math.max(1, (height - 24 - 48 - 24) / ROW); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        if (deleteButton != null && System.currentTimeMillis() >= deleteArmedUntil) deleteButton.setMessage(Component.literal("Delete"));

        // Kit list
        int lr = listRows();
        g.fill(4, 22, 8 + LIST_W, 24 + lr * ROW, 0xC0101010);
        List<Kit> kits = ClientConfig.kits;
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, kits.size() - lr)));
        for (int i = 0; i < lr && listScroll + i < kits.size(); i++) {
            int idx = listScroll + i;
            Kit k = kits.get(idx);
            int y = 24 + i * ROW;
            boolean hover = mx >= 6 && mx < 6 + LIST_W && my >= y && my < y + ROW;
            if (idx == selected) g.fill(6, y, 6 + LIST_W, y + ROW, 0x80406090);
            else if (hover) g.fill(6, y, 6 + LIST_W, y + ROW, 0x40FFFFFF);
            g.item(k.iconStack(), 7, y + 1);
            g.text(font, fit(font, k.name, LIST_W - 24), 26, y + 5, idx == selected ? 0xFFFFFF80 : 0xFFE0E0E0);
            final int fi = idx;
            hots.add(new Hot(6, y, LIST_W, ROW, () -> { selected = fi; rebuildWidgets(); }));
        }
        if (kits.isEmpty()) g.text(font, "No kits yet", 10, 30, 0xFF888888);

        // Items
        Kit k = kit();
        g.fill(gridX - 2, gridY - 2, gridX + cols * SLOT + 2, gridY + rows * SLOT + 2, 0xC0101010);
        ItemStack hovered = null;
        int hoveredIdx = -1;
        if (k != null) {
            for (int i = 0; i < k.items.size() && i < cols * rows; i++) {
                ItemStack s = k.items.get(i);
                int x = gridX + (i % cols) * SLOT, y = gridY + (i / cols) * SLOT;
                boolean hover = mx >= x && mx < x + SLOT && my >= y && my < y + SLOT;
                g.fill(x, y, x + SLOT - 1, y + SLOT - 1, i == k.icon ? 0x70C8A000 : 0x40FFFFFF);
                if (hover) { g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0x80FFFFFF); hovered = s; hoveredIdx = i; }
                g.item(s, x + 1, y + 1);
                g.itemDecorations(font, s, x + 1, y + 1);
            }
            if (k.items.isEmpty()) g.text(font, "Empty. Press \"Add items\" to fill it.", gridX + 4, gridY + 4, 0xFF888888);
            if (k.items.size() > cols * rows) g.text(font, "+" + (k.items.size() - cols * rows) + " more", gridX, gridY + rows * SLOT + 4, 0xFFAAAAAA);
            int total = k.items.stream().mapToInt(ItemStack::getCount).sum();
            g.text(font, k.items.size() + " stacks, " + total + " items  |  Left: give one  Right: remove  Middle: set icon  Scroll: change amount",
                    gridX, height - 14, 0xFF888888);
        }
        drawToast(g, width / 2, height - 30);
        if (hovered != null) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, hovered));
            lines.add(Component.literal("Amount: " + hovered.getCount()).withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, lines, mx, my);
        }
    }

    private int itemAt(double mx, double my) {
        Kit k = kit();
        if (k == null || mx < gridX || my < gridY) return -1;
        int c = (int) ((mx - gridX) / SLOT), r = (int) ((my - gridY) / SLOT);
        if (c >= cols || r >= rows) return -1;
        int i = r * cols + c;
        return i < k.items.size() ? i : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        int i = itemAt(event.x(), event.y());
        if (i < 0) return false;
        Kit k = kit();
        ItemStack s = k.items.get(i);
        switch (event.button()) {
            case 0 -> { if (Giver.give(s, s.getCount(), false)) toast("Gave " + s.getCount() + " x " + s.getHoverName().getString()); }
            case 1 -> {
                k.items.remove(i);
                if (k.icon >= k.items.size()) k.icon = 0;
                ClientConfig.save();
            }
            case 2 -> { k.icon = i; ClientConfig.save(); }
            default -> { }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int i = itemAt(mx, my);
        if (i >= 0 && sy != 0) {
            ItemStack s = kit().items.get(i);
            int step = minecraft.hasShiftDown() ? 16 : 1;
            s.setCount(Math.max(1, Math.min(64 * 36, s.getCount() + (sy > 0 ? step : -step))));
            ClientConfig.save();
            return true;
        }
        if (mx < 8 + LIST_W && sy != 0) {
            listScroll -= (int) Math.signum(sy);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
