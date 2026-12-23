package dev.itemgiver.client;

import com.google.gson.JsonObject;
import dev.itemgiver.SpawnPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Spawn any mob or entity (other mods' too) with options, and save setups you use a lot. */
public class MobsScreen extends BaseScreen {
    private record Mob(String id, Component name, ItemStack icon, MobCategory category) {}

    private static final String[] CATS = {"All", "Hostile", "Passive", "Bosses", "Objects", "Other mods"};
    private static final Set<String> BOSSES = Set.of("minecraft:ender_dragon", "minecraft:wither", "minecraft:warden", "minecraft:elder_guardian");
    private static final String[] FLAG_NAMES = {"Baby", "No AI", "Glowing", "Hold my items", "Wear my armor", "Silent", "Can't be hurt"};
    private static final int[] FLAG_BITS = {SpawnPayload.BABY, SpawnPayload.NO_AI, SpawnPayload.GLOWING, SpawnPayload.HELD,
            SpawnPayload.ARMOR, SpawnPayload.SILENT, SpawnPayload.INVULNERABLE};
    private static final int ROW = 18;

    private static String selectedId = "minecraft:pig";
    private static int category, flags, where;
    private static String countText = "1", nameText = "", filterText = "";

    private final List<Mob> all = new ArrayList<>();
    private final List<Mob> shown = new ArrayList<>();
    private EditBox search, countBox, nameBox;
    private Button spawnButton;
    private long confirmUntil;
    private int listX, listY, listW, listRows, scroll, rx, rw, setupsY;

    public MobsScreen() { super("Item Giver: Mobs"); }

    @Override
    protected void init() {
        ClientConfig.load();
        addNav(2);
        all.clear();
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            if (!t.canSummon() || id.toString().equals("minecraft:player")) continue;
            ItemStack icon = SpawnEggItem.byId(t).map(ItemStack::new).orElse(ItemStack.EMPTY);
            if (icon.isEmpty()) {
                var item = BuiltInRegistries.ITEM.getValue(id);
                icon = item != null && item != Items.AIR ? new ItemStack(item) : new ItemStack(Items.NAME_TAG);
            }
            all.add(new Mob(id.toString(), t.getDescription(), icon, t.getCategory()));
        }
        all.sort((a, b) -> a.name().getString().compareToIgnoreCase(b.name().getString()));

        listX = 6;
        listW = Math.min(170, width / 2 - 10);
        listY = 46;
        listRows = Math.max(3, (height - listY - 8) / ROW);
        search = new EditBox(font, listX, 24, listW - 74, 18, Component.literal("Search"));
        search.setHint(Component.literal("Search mobs...").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(filterText);
        search.setResponder(s -> { filterText = s; scroll = 0; refilter(); });
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal(CATS[category]), b -> {
            category = (category + 1) % CATS.length;
            b.setMessage(Component.literal(CATS[category]));
            scroll = 0;
            refilter();
        }).bounds(listX + listW - 70, 24, 70, 18).build());

        rx = listX + listW + 12;
        rw = width - rx - 8;
        int y = 46;
        countBox = new EditBox(font, rx + 44, y, 40, 18, Component.literal("Count"));
        countBox.setMaxLength(4);
        countBox.setValue(countText);
        countBox.setResponder(s -> countText = s);
        addRenderableWidget(countBox);
        nameBox = new EditBox(font, rx + 130, y, rw - 130, 18, Component.literal("Name"));
        nameBox.setMaxLength(64);
        nameBox.setHint(Component.literal("Name tag (optional, & colors)").withStyle(ChatFormatting.DARK_GRAY));
        nameBox.setValue(nameText);
        nameBox.setResponder(s -> nameText = s);
        addRenderableWidget(nameBox);
        y += 24;
        int half = (rw - 4) / 2;
        for (int i = 0; i < FLAG_NAMES.length; i++) {
            final int bit = FLAG_BITS[i];
            final String n = FLAG_NAMES[i];
            addRenderableWidget(Button.builder(Component.literal(flagLabel(n, bit)), b -> {
                flags ^= bit;
                b.setMessage(Component.literal(flagLabel(n, bit)));
            }).bounds(rx + (i % 2) * (half + 4), y + (i / 2) * 20, half, 18).build());
        }
        int i = FLAG_NAMES.length;
        addRenderableWidget(Button.builder(Component.literal(whereLabel()), b -> {
            where = 1 - where;
            b.setMessage(Component.literal(whereLabel()));
        }).bounds(rx + (i % 2) * (half + 4), y + (i / 2) * 20, half, 18).tooltip(Tooltip.create(Component.literal(
                "Spawn around you, or on the block you're looking at"))).build());
        y += ((FLAG_NAMES.length + 2) / 2) * 20 + 4;
        spawnButton = addRenderableWidget(Button.builder(Component.literal("Spawn").withStyle(ChatFormatting.GREEN), b -> spawn())
                .bounds(rx, y, half, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Save setup"), b -> saveSetup())
                .bounds(rx + half + 4, y, half, 20).tooltip(Tooltip.create(Component.literal(
                        "Remember this mob with these options; it shows up in the list below"))).build());
        setupsY = y + 28;
        refilter();
    }

    private static String flagLabel(String n, int bit) { return ((flags & bit) != 0 ? "[x] " : "[ ] ") + n; }
    private static String whereLabel() { return "At: " + (where == 0 ? "Me" : "Where I look"); }

    private void refilter() {
        shown.clear();
        String q = filterText.trim().toLowerCase(Locale.ROOT);
        for (Mob m : all) {
            if (!q.isEmpty() && !m.name().getString().toLowerCase(Locale.ROOT).contains(q) && !m.id().contains(q)) continue;
            boolean ok = switch (category) {
                case 1 -> m.category() == MobCategory.MONSTER;
                case 2 -> m.category() != MobCategory.MONSTER && m.category() != MobCategory.MISC;
                case 3 -> BOSSES.contains(m.id());
                case 4 -> m.category() == MobCategory.MISC;
                case 5 -> !m.id().startsWith("minecraft:");
                default -> true;
            };
            if (ok) shown.add(m);
        }
    }

    private Mob selected() {
        for (Mob m : all) if (m.id().equals(selectedId)) return m;
        return all.isEmpty() ? null : all.get(0);
    }

    private void spawn() {
        Mob m = selected();
        if (m == null) return;
        if (!ClientPlayNetworking.canSend(SpawnPayload.TYPE)) {
            toast("This server doesn't have Item Giver 2.1");
            return;
        }
        int count = parseInt(countText, 1, 1, 1000);
        boolean risky = count >= 25 || BOSSES.contains(m.id());
        if (risky && System.currentTimeMillis() > confirmUntil) {
            confirmUntil = System.currentTimeMillis() + 4000;
            spawnButton.setMessage(Component.literal("Click again to confirm").withStyle(ChatFormatting.RED));
            return;
        }
        confirmUntil = 0;
        spawnButton.setMessage(Component.literal("Spawn").withStyle(ChatFormatting.GREEN));
        ClientPlayNetworking.send(new SpawnPayload(m.id(), count, flags, nameText, where));
    }

    private void saveSetup() {
        Mob m = selected();
        if (m == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("entity", m.id());
        o.addProperty("count", parseInt(countText, 1, 1, 1000));
        o.addProperty("flags", flags);
        o.addProperty("name", nameText);
        o.addProperty("where", where);
        ClientConfig.spawnSetups.add(0, o);
        while (ClientConfig.spawnSetups.size() > 20) ClientConfig.spawnSetups.remove(ClientConfig.spawnSetups.size() - 1);
        ClientConfig.save();
        toast("Saved setup");
    }

    private void loadSetup(JsonObject o) {
        selectedId = o.get("entity").getAsString();
        countText = String.valueOf(o.get("count").getAsInt());
        flags = o.get("flags").getAsInt();
        nameText = o.get("name").getAsString();
        where = o.get("where").getAsInt();
        rebuildWidgets();
        toast("Loaded setup");
    }

    private String setupLabel(JsonObject o) {
        String id = o.get("entity").getAsString();
        String name = id;
        for (Mob m : all) if (m.id().equals(id)) name = m.name().getString();
        String n = o.get("name").getAsString();
        return o.get("count").getAsInt() + " x " + name + (n.isBlank() ? "" : " \"" + n + "\"");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        if (confirmUntil > 0 && System.currentTimeMillis() > confirmUntil) {
            confirmUntil = 0;
            spawnButton.setMessage(Component.literal("Spawn").withStyle(ChatFormatting.GREEN));
        }
        g.fill(listX - 2, listY - 2, listX + listW + 2, listY + listRows * ROW + 2, 0xC0101010);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, shown.size() - listRows)));
        for (int i = 0; i < listRows && scroll + i < shown.size(); i++) {
            Mob m = shown.get(scroll + i);
            int y = listY + i * ROW;
            boolean hover = mx >= listX && mx < listX + listW && my >= y && my < y + ROW;
            if (m.id().equals(selectedId)) g.fill(listX, y, listX + listW, y + ROW, 0x80406090);
            else if (hover) g.fill(listX, y, listX + listW, y + ROW, 0x40FFFFFF);
            g.item(m.icon(), listX + 1, y + 1);
            int color = BOSSES.contains(m.id()) ? 0xFFFF8080 : m.category() == MobCategory.MONSTER ? 0xFFFFC080 : 0xFFE0E0E0;
            g.text(font, fit(font, m.name().getString(), listW - 22), listX + 20, y + 5, color);
            final String id = m.id();
            hots.add(new Hot(listX, y, listW, ROW, () -> selectedId = id));
        }
        if (shown.isEmpty()) g.text(font, "No mobs match.", listX + 4, listY + 4, 0xFF888888);
        g.text(font, shown.size() + " mobs", listX, listY + listRows * ROW + 4 > height - 10 ? height - 10 : listY + listRows * ROW + 4, 0xFF777777);

        Mob sel = selected();
        if (sel != null) {
            g.item(sel.icon(), rx, 24);
            g.text(font, sel.name(), rx + 20, 24, 0xFFFFFFFF);
            g.text(font, sel.id(), rx + 20, 34, 0xFF777777);
        }
        g.text(font, "Count", rx, 51, 0xFFAAAAAA);
        g.text(font, "Name", rx + 98, 51, 0xFFAAAAAA);

        g.text(font, "Saved setups (click to load, right-click to remove)", rx, setupsY, 0xFFAAAAAA);
        int y = setupsY + 12;
        for (int i = 0; i < ClientConfig.spawnSetups.size() && y < height - 12; i++, y += 11) {
            JsonObject o = ClientConfig.spawnSetups.get(i);
            final int fi = i;
            link(g, fit(font, setupLabel(o), rw), rx, y, 0xFF80C0FF, () -> loadSetup(ClientConfig.spawnSetups.get(fi)));
        }
        if (ClientConfig.spawnSetups.isEmpty()) g.text(font, "None yet", rx, y, 0xFF666666);
        drawToast(g, rx + rw / 2, height - 24);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 1) {
            for (Hot h : hots) {
                if (h.hit(event.x(), event.y()) && h.x() == rx && h.y() > setupsY) {
                    int idx = (h.y() + 2 - setupsY - 12) / 11;
                    if (idx >= 0 && idx < ClientConfig.spawnSetups.size()) {
                        ClientConfig.spawnSetups.remove(idx);
                        ClientConfig.save();
                        toast("Removed setup");
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx < listX + listW && sy != 0) {
            scroll -= (int) Math.signum(sy) * 3;
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
