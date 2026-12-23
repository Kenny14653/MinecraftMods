package dev.itemgiver.client;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Random item generators: enchanted gear, potions, fireworks, discs, eggs, palettes, loot and "Surprise me". */
public class RandomScreen extends BaseScreen {
    private static final Random R = new Random();
    private static final String[] LEVELS = {"Normal", "Boosted (up to 10)", "Extreme (up to 255)"};
    private static final String[] ADJ = {"Ancient", "Blazing", "Cursed", "Divine", "Echoing", "Frozen", "Gilded", "Hollow", "Infernal",
            "Lucky", "Mystic", "Phantom", "Radiant", "Shadow", "Stormy", "Thorned", "Void", "Whispering", "Wild", "Emerald"};
    private static final String[] NOUN = {"Fang", "Whisper", "Doom", "Dawn", "Ember", "Tide", "Crown", "Wrath", "Bloom", "Fury",
            "Shard", "Echo", "Howl", "Star", "Heart", "Veil", "Storm", "Thorn", "Spark", "Legacy"};
    private static final String[] COLORS = {"&c", "&6", "&e", "&a", "&b", "&d", "&5", "&9"};

    private record Gen(String label, String tip, Supplier<List<ItemStack>> make) {}

    private static List<ItemStack> last = new ArrayList<>();
    private static int lastGen = -1;
    private final List<Gen> gens = new ArrayList<>();
    private EditBox amountBox;
    private static String amountText = "1";
    private int gx, gw, previewY;

    public RandomScreen() { super("Item Giver: Random"); }

    @Override
    protected void init() {
        ClientConfig.load();
        addNav(4);
        gens.clear();
        gens.add(new Gen("Enchanted weapon", "A random weapon with random enchantments",
                () -> one(enchanted(pick(s -> s.has(DataComponents.WEAPON) && s.isDamageableItem())))));
        gens.add(new Gen("Enchanted armor", "A random armor piece with random enchantments",
                () -> one(enchanted(pick(RandomScreen::isArmor)))));
        gens.add(new Gen("Enchanted tool", "A random tool with random enchantments",
                () -> one(enchanted(pick(s -> s.has(DataComponents.TOOL) && s.isDamageableItem() && !s.has(DataComponents.WEAPON))))));
        gens.add(new Gen("Enchanted book", "A book with 1 to 4 random enchantments", () -> one(enchanted(new ItemStack(Items.ENCHANTED_BOOK)))));
        gens.add(new Gen("Potion", "A random potion, splash potion, lingering potion or tipped arrow", () -> one(potion())));
        gens.add(new Gen("Suspicious stew", "Stew with a random effect", () -> one(stew())));
        gens.add(new Gen("Firework", "A rocket with random colors, shapes and flight time", () -> one(firework())));
        gens.add(new Gen("Music disc", "A random music disc", () -> one(pick(s -> s.has(DataComponents.JUKEBOX_PLAYABLE)))));
        gens.add(new Gen("Spawn egg", "A random spawn egg", () -> one(pick(s -> s.getItem() instanceof SpawnEggItem))));
        gens.add(new Gen("Any item", "Anything from the item menu", () -> one(anyItem())));
        gens.add(new Gen("Block palette", "6 random building blocks that go together (same creative tab)", RandomScreen::palette));
        gens.add(new Gen("Loot bundle", "8 random items, like a treasure chest", () -> {
            List<ItemStack> l = new ArrayList<>();
            for (int i = 0; i < 8; i++) l.add(maybeEnchant(anyItem()));
            return l;
        }));
        gens.add(new Gen("Surprise me!", "A random item with random enchantments and a random name", () -> {
            ItemStack s = maybeEnchant(anyItem());
            s.set(DataComponents.CUSTOM_NAME, randomName());
            return one(s);
        }));

        gw = Math.min(440, width - 20);
        gx = (width - gw) / 2;
        int colsN = 3, bw = (gw - (colsN - 1) * 4) / colsN;
        int y = 24;
        for (int i = 0; i < gens.size(); i++) {
            Gen gen = gens.get(i);
            final int fi = i;
            addRenderableWidget(Button.builder(Component.literal(gen.label()), b -> generate(fi))
                    .bounds(gx + (i % colsN) * (bw + 4), y + (i / colsN) * 20, bw, 18).tooltip(Tooltip.create(Component.literal(gen.tip()))).build());
        }
        y += ((gens.size() + colsN - 1) / colsN) * 20 + 4;
        int half = (gw - 8) / 3;
        addRenderableWidget(Button.builder(Component.literal("Levels: " + LEVELS[ClientConfig.randomLevels]), b -> {
            ClientConfig.randomLevels = (ClientConfig.randomLevels + 1) % LEVELS.length;
            b.setMessage(Component.literal("Levels: " + LEVELS[ClientConfig.randomLevels]));
            ClientConfig.save();
        }).bounds(gx, y, half, 18).tooltip(Tooltip.create(Component.literal("How strong random enchantments can be"))).build());
        addRenderableWidget(Button.builder(Component.literal(namesLabel()), b -> {
            ClientConfig.randomNames = !ClientConfig.randomNames;
            b.setMessage(Component.literal(namesLabel()));
            ClientConfig.save();
        }).bounds(gx + half + 4, y, half, 18).tooltip(Tooltip.create(Component.literal("Give enchanted gear random names like \"Frozen Fang\""))).build());
        amountBox = new EditBox(font, gx + 2 * (half + 4) + 50, y, gw - 2 * (half + 4) - 50, 18, Component.literal("Amount"));
        amountBox.setMaxLength(4);
        amountBox.setValue(amountText);
        amountBox.setResponder(s -> amountText = s);
        addRenderableWidget(amountBox);
        y += 26;
        previewY = y;
        int pb = (gw - 12) / 4;
        int by = Math.min(height - 26, previewY + 34);
        addRenderableWidget(Button.builder(Component.literal("Give").withStyle(ChatFormatting.GREEN), b -> giveLast())
                .bounds(gx, by, pb, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reroll"), b -> { if (lastGen >= 0) generate(lastGen); })
                .bounds(gx + pb + 4, by, pb, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Customize"), b -> {
            if (!last.isEmpty()) minecraft.gui.setScreen(new ItemEditorScreen(this, last.get(0)));
        }).bounds(gx + 2 * (pb + 4), by, pb, 20).tooltip(Tooltip.create(Component.literal("Open the first item in the item editor"))).build());
        addRenderableWidget(Button.builder(Component.literal("Save favorite"), b -> {
            for (ItemStack s : last) if (!ClientConfig.isFavorite(s)) ClientConfig.toggleFavorite(s);
            if (!last.isEmpty()) toast("Saved to favorites");
        }).bounds(gx + 3 * (pb + 4), by, gw - 3 * (pb + 4), 20).build());
    }

    private static String namesLabel() { return "Random names: " + (ClientConfig.randomNames ? "On" : "Off"); }

    private void generate(int i) {
        lastGen = i;
        try {
            last = new ArrayList<>(gens.get(i).make().get());
            last.removeIf(ItemStack::isEmpty);
        } catch (Exception e) {
            last = new ArrayList<>();
        }
        if (last.isEmpty()) toast("Nothing found for that");
    }

    private void giveLast() {
        if (last.isEmpty()) { toast("Pick a generator first"); return; }
        int n = parseInt(amountText, 1, 1, 2304);
        int given = 0;
        for (ItemStack s : last) if (Giver.give(s, Math.max(n, s.getCount()))) given++;
        if (given > 0) toast(given == 1 ? "Gave " + last.get(0).getHoverName().getString() : "Gave " + given + " items");
    }

    // ---- Generators ----

    private static List<ItemStack> one(ItemStack s) { List<ItemStack> l = new ArrayList<>(); l.add(s); return l; }

    private static boolean isArmor(ItemStack s) {
        Equippable e = s.get(DataComponents.EQUIPPABLE);
        if (e == null || !s.isDamageableItem()) return false;
        EquipmentSlot slot = e.slot();
        return slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
    }

    private static ItemStack pick(Predicate<ItemStack> filter) {
        List<ItemStack> pool = new ArrayList<>();
        for (Catalog.Entry e : Catalog.all()) if (!e.hidden && filter.test(e.stack)) pool.add(e.stack);
        return pool.isEmpty() ? ItemStack.EMPTY : pool.get(R.nextInt(pool.size())).copy();
    }

    private static ItemStack anyItem() {
        List<Catalog.Entry> all = Catalog.all();
        return all.isEmpty() ? ItemStack.EMPTY : all.get(R.nextInt(all.size())).stack.copy();
    }

    private static ItemStack maybeEnchant(ItemStack s) {
        return s.isDamageableItem() && R.nextBoolean() ? enchanted(s) : s;
    }

    private static int level(int max) {
        return switch (ClientConfig.randomLevels) {
            case 1 -> max + R.nextInt(Math.max(1, 11 - max));
            case 2 -> 10 + R.nextInt(246);
            default -> 1 + R.nextInt(Math.max(1, max));
        };
    }

    private static ItemStack enchanted(ItemStack s) {
        if (s.isEmpty()) return s;
        var mc = net.minecraft.client.Minecraft.getInstance();
        boolean book = s.is(Items.ENCHANTED_BOOK);
        List<Holder<Enchantment>> pool = new ArrayList<>();
        mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(h -> book || h.value().isSupportedItem(s)).forEach(pool::add);
        if (pool.isEmpty()) return s;
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        int n = 1 + R.nextInt(Math.min(4, pool.size()));
        List<Holder<Enchantment>> chosen = new ArrayList<>();
        for (int tries = 0; chosen.size() < n && tries < 50; tries++) {
            Holder<Enchantment> h = pool.get(R.nextInt(pool.size()));
            boolean clash = false;
            for (Holder<Enchantment> c : chosen) if (c == h || !Enchantment.areCompatible(c, h)) clash = true;
            if (!clash) chosen.add(h);
        }
        for (Holder<Enchantment> h : chosen) m.set(h, Math.min(255, level(h.value().getMaxLevel())));
        s.set(book ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, m.toImmutable());
        if (ClientConfig.randomNames && !book) s.set(DataComponents.CUSTOM_NAME, randomName());
        return s;
    }

    private static Component randomName() {
        String c = COLORS[R.nextInt(COLORS.length)];
        return Component.literal((c + ADJ[R.nextInt(ADJ.length)] + " " + NOUN[R.nextInt(NOUN.length)]).replace('&', '\u00a7'));
    }

    private static ItemStack potion() {
        List<Holder.Reference<Potion>> pots = BuiltInRegistries.POTION.listElements().toList();
        if (pots.isEmpty()) return ItemStack.EMPTY;
        Item[] kinds = {Items.POTION, Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.TIPPED_ARROW};
        return PotionContents.createItemStack(kinds[R.nextInt(kinds.length)], pots.get(R.nextInt(pots.size())));
    }

    private static ItemStack stew() {
        List<Holder.Reference<MobEffect>> effects = BuiltInRegistries.MOB_EFFECT.listElements().toList();
        ItemStack s = new ItemStack(Items.SUSPICIOUS_STEW);
        Holder<MobEffect> e = effects.get(R.nextInt(effects.size()));
        s.set(DataComponents.SUSPICIOUS_STEW_EFFECTS,
                new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(e, 20 * (5 + R.nextInt(56))))));
        return s;
    }

    private static ItemStack firework() {
        ItemStack s = new ItemStack(Items.FIREWORK_ROCKET);
        FireworkExplosion.Shape[] shapes = FireworkExplosion.Shape.values();
        List<FireworkExplosion> ex = new ArrayList<>();
        int n = 1 + R.nextInt(3);
        for (int i = 0; i < n; i++) {
            IntArrayList colors = new IntArrayList(), fades = new IntArrayList();
            for (int c = 0, k = 1 + R.nextInt(3); c < k; c++) colors.add(R.nextInt(0xFFFFFF));
            if (R.nextBoolean()) fades.add(R.nextInt(0xFFFFFF));
            ex.add(new FireworkExplosion(shapes[R.nextInt(shapes.length)], colors, fades, R.nextBoolean(), R.nextBoolean()));
        }
        s.set(DataComponents.FIREWORKS, new Fireworks(1 + R.nextInt(3), ex));
        return s;
    }

    private static List<ItemStack> palette() {
        List<Catalog.Category> tabs = Catalog.tabs();
        Catalog.Category building = null;
        for (Catalog.Category c : tabs) if (c.key().contains("building")) building = c;
        List<Catalog.Entry> pool = new ArrayList<>();
        if (building != null) pool.addAll(building.entries());
        else pool.addAll(Catalog.all());
        pool.removeIf(e -> e.hidden || !(e.stack.getItem() instanceof net.minecraft.world.item.BlockItem));
        List<ItemStack> out = new ArrayList<>();
        if (pool.isEmpty()) return out;
        // Building blocks are listed in families (stone, stone stairs, stone slab...), so take a nearby run plus a few random accents.
        int start = R.nextInt(pool.size());
        for (int i = 0; i < 3 && start + i < pool.size(); i++) out.add(pool.get(start + i).stack.copyWithCount(64));
        while (out.size() < 6) out.add(pool.get(R.nextInt(pool.size())).stack.copyWithCount(64));
        return out;
    }

    // ---- Rendering ----

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractRenderState(g, mx, my, partial);
        drawTitle(g);
        g.text(font, "Amount", gx + 2 * ((gw - 8) / 3 + 4) + 8, previewY - 21, 0xFFAAAAAA);
        g.fill(gx - 2, previewY - 2, gx + gw + 2, previewY + 26, 0xC0101010);
        ItemStack hovered = null;
        if (last.isEmpty()) {
            g.text(font, "Click a generator above. The result shows here before you give it.", gx + 4, previewY + 8, 0xFF888888);
        } else {
            int x = gx + 4;
            for (ItemStack s : last) {
                g.fill(x, previewY + 3, x + 18, previewY + 21, 0x40FFFFFF);
                g.item(s, x + 1, previewY + 4);
                if (mx >= x && mx < x + 18 && my >= previewY + 3 && my < previewY + 21) hovered = s;
                x += 20;
            }
            if (last.size() == 1) g.text(font, fit(font, last.get(0).getHoverName().getString(), gw - 40), x + 4, previewY + 8, 0xFFFFFFFF);
        }
        drawToast(g, width / 2, height - 12);
        if (hovered != null) g.setComponentTooltipForNextFrame(font, Screen.getTooltipFromItem(minecraft, hovered), mx, my);
    }
}
