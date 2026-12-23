package dev.itemgiver.client;

import dev.itemgiver.ItemGiver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Every giveable thing, grouped the way the creative menu groups it. Rebuilt per world. */
public final class Catalog {
    public static final class Entry {
        public final ItemStack stack;
        public final String id;
        public final String namespace;
        public final String nameLower;
        public final String search;
        public final boolean hidden;
        public final int order;

        Entry(ItemStack stack, boolean hidden, int order) {
            this.stack = stack;
            this.hidden = hidden;
            this.order = order;
            Identifier key;
            if (hidden) {
                net.minecraft.world.level.block.Block b = dev.itemgiver.BlockPlacerItem.blockOf(stack);
                key = b == null ? BuiltInRegistries.ITEM.getKey(stack.getItem()) : BuiltInRegistries.BLOCK.getKey(b);
            } else {
                key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            }
            this.id = key.toString();
            this.namespace = key.getNamespace();
            this.nameLower = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            StringBuilder sb = new StringBuilder(nameLower).append(' ').append(id);
            if (hidden) sb.append(" hidden block");
            try {
                for (Component line : Screen.getTooltipFromItem(Minecraft.getInstance(), stack)) sb.append(' ').append(line.getString());
            } catch (Throwable ignored) {
            }
            this.search = sb.toString().toLowerCase(Locale.ROOT);
        }
    }

    public record Category(String key, Component name, ItemStack icon, List<Entry> entries) {}

    private static Object builtFor;
    private static List<Entry> all = List.of();
    private static List<Category> tabs = List.of();
    private static List<Entry> hidden = List.of();
    private static List<Entry> other = List.of();
    private static final Map<Integer, Entry> byHash = new HashMap<>();

    private Catalog() {}

    public static List<Entry> all() { build(); return all; }
    public static List<Category> tabs() { build(); return tabs; }
    public static List<Entry> hidden() { build(); return hidden; }
    public static List<Entry> other() { build(); return other; }

    /** An entry for any stack (used for favorites, recent and customized items). */
    public static Entry entryFor(ItemStack stack) {
        build();
        ItemStack one = stack.copyWithCount(1);
        Entry e = byHash.get(ItemStack.hashItemAndComponents(one));
        if (e != null && ItemStack.isSameItemSameComponents(e.stack, one)) return e;
        return new Entry(one, one.getItem() == ItemGiver.BLOCK_PLACER, Integer.MAX_VALUE);
    }

    public static void invalidate() { builtFor = null; }

    private static void build() {
        Minecraft mc = Minecraft.getInstance();
        Object key = mc.level == null ? null : mc.level.registryAccess();
        if (key != null && key == builtFor) return;

        byHash.clear();
        List<Entry> allList = new ArrayList<>();
        List<Category> tabList = new ArrayList<>();
        Set<Item> covered = new HashSet<>();
        int[] order = {0};

        if (mc.level != null && mc.player != null) {
            try {
                CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
                for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
                    if (tab.getType() != CreativeModeTab.Type.CATEGORY) continue;
                    List<Entry> tabEntries = new ArrayList<>();
                    Set<Integer> inTab = new HashSet<>();
                    for (ItemStack s : tab.getDisplayItems()) {
                        Entry e = intern(s, allList, covered, order);
                        if (e != null && inTab.add(ItemStack.hashItemAndComponents(e.stack))) tabEntries.add(e);
                    }
                    if (tabEntries.isEmpty()) continue;
                    Identifier tabId = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
                    tabList.add(new Category(tabId == null ? "tab" + tabList.size() : tabId.toString(),
                            tab.getDisplayName(), tab.getIconItem(), tabEntries));
                }
            } catch (Throwable t) {
                System.err.println("[Item Giver] Couldn't read creative tabs: " + t);
            }
        }

        List<Entry> otherList = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR || item == ItemGiver.BLOCK_PLACER || covered.contains(item)) continue;
            Entry e = intern(new ItemStack(item), allList, covered, order);
            if (e != null) otherList.add(e);
        }

        List<Entry> hiddenList = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!ItemGiver.isItemlessBlock(block)) continue;
            Entry e = new Entry(ItemGiver.placerFor(block, 1), true, order[0]++);
            hiddenList.add(e);
            allList.add(e);
            byHash.put(ItemStack.hashItemAndComponents(e.stack), e);
        }

        all = allList;
        tabs = tabList;
        other = otherList;
        hidden = hiddenList;
        builtFor = key;
    }

    private static Entry intern(ItemStack stack, List<Entry> allList, Set<Item> covered, int[] order) {
        if (stack.isEmpty() || stack.getItem() == ItemGiver.BLOCK_PLACER) return null;
        ItemStack one = stack.copyWithCount(1);
        int h = ItemStack.hashItemAndComponents(one);
        Entry e = byHash.get(h);
        if (e != null) return e;
        e = new Entry(one, false, order[0]++);
        byHash.put(h, e);
        allList.add(e);
        covered.add(one.getItem());
        return e;
    }
}
