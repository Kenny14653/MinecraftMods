package dev.itemgiver;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sorts anything that holds items: inventories, chests, shulker boxes, other mods' storage, and the insides of
 * shulker and bundle items. It works out the new layout first and only then writes it, so items can't get lost.
 */
public final class Sorter {
    /** Sort orders. */
    public static final int BY_TYPE = 0, BY_NAME = 1, BY_AMOUNT = 2;
    /** Smallest thing that counts as storage (a hopper). Smaller ones are machines. */
    public static final int MIN_SIZE = 5;

    private Sorter() {}

    /** A row of places that items can be in. */
    interface Cells {
        int size();
        ItemStack get(int i);
        void set(int i, ItemStack stack);
        default boolean accepts(int i, ItemStack stack) { return true; }
        default int max(int i, ItemStack stack) { return stack.getMaxStackSize(); }
    }

    static Cells of(Container c, int from, int to) {
        return new Cells() {
            @Override public int size() { return to - from; }
            @Override public ItemStack get(int i) { return c.getItem(from + i); }
            @Override public void set(int i, ItemStack s) { c.setItem(from + i, s); }
            @Override public boolean accepts(int i, ItemStack s) { return c.canPlaceItem(from + i, s); }
            @Override public int max(int i, ItemStack s) { return c.getMaxStackSize(s); }
        };
    }

    static Cells of(List<Slot> slots) {
        return new Cells() {
            @Override public int size() { return slots.size(); }
            @Override public ItemStack get(int i) { return slots.get(i).getItem(); }
            @Override public void set(int i, ItemStack s) { slots.get(i).set(s); }
            @Override public boolean accepts(int i, ItemStack s) { return slots.get(i).mayPlace(s); }
            @Override public int max(int i, ItemStack s) { return slots.get(i).getMaxStackSize(s); }
        };
    }

    static Comparator<ItemStack> order(int mode) {
        Comparator<ItemStack> type = Comparator.comparingInt(s -> BuiltInRegistries.ITEM.getId(s.getItem()));
        Comparator<ItemStack> name = Comparator.comparing(s -> s.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER);
        Comparator<ItemStack> amount = Comparator.comparingInt(s -> -s.getCount());
        return switch (mode) {
            case BY_NAME -> name.thenComparing(type).thenComparing(amount);
            default -> type.thenComparing(name).thenComparing(amount);
        };
    }

    /**
     * Merges matching stacks, then puts them in order (or leaves each at its first place if reorder is false).
     * Returns false, with nothing changed, if an item isn't allowed in the place it would go.
     */
    static boolean sort(Cells c, boolean reorder, int mode) {
        List<ItemStack> merged = new ArrayList<>();
        List<Integer> firstSlot = new ArrayList<>();
        for (int i = 0; i < c.size(); i++) {
            ItemStack s = c.get(i);
            if (s.isEmpty()) continue;
            s = s.copy();
            for (int j = 0; j < merged.size() && !s.isEmpty(); j++) {
                ItemStack m = merged.get(j);
                int max = Math.min(c.max(firstSlot.get(j), m), m.getMaxStackSize());
                if (m.getCount() < max && ItemStack.isSameItemSameComponents(m, s)) {
                    int move = Math.min(s.getCount(), max - m.getCount());
                    m.grow(move);
                    s.shrink(move);
                }
            }
            if (!s.isEmpty()) { merged.add(s); firstSlot.add(i); }
        }
        ItemStack[] out = new ItemStack[c.size()];
        if (reorder) {
            if (mode == BY_AMOUNT) {
                // Biggest totals first, keeping all stacks of one item together.
                Map<Object, Integer> totals = new java.util.HashMap<>();
                for (ItemStack s : merged) totals.merge(s.getItem(), s.getCount(), Integer::sum);
                merged.sort(Comparator.comparingInt((ItemStack s) -> -totals.get(s.getItem())).thenComparing(order(BY_TYPE)));
            } else {
                merged.sort(order(mode));
            }
            for (int i = 0; i < merged.size(); i++) out[i] = merged.get(i);
        } else {
            for (int i = 0; i < merged.size(); i++) out[firstSlot.get(i)] = merged.get(i);
        }
        for (int i = 0; i < out.length; i++) {
            if (out[i] != null && !ItemStack.matches(out[i], c.get(i)) && !c.accepts(i, out[i])) return false;
        }
        for (int i = 0; i < out.length; i++) c.set(i, ItemStack.EMPTY);
        for (int i = 0; i < out.length; i++) if (out[i] != null) c.set(i, out[i]);
        return true;
    }

    /**
     * The storage slots of an open screen: the biggest group that isn't the player's own inventory.
     * Empty for machines (furnaces, crafting tables, anvils, brewing stands...) and for slots you can't take from.
     * Used by the client too, to decide whether to show the Sort buttons.
     */
    public static List<Slot> storageSlots(AbstractContainerMenu menu, Player player) {
        if (menu instanceof AbstractCraftingMenu || menu instanceof AbstractFurnaceMenu || menu instanceof BrewingStandMenu
                || menu instanceof CrafterMenu || menu instanceof ItemCombinerMenu) return List.of();
        Map<Container, List<Slot>> groups = new IdentityHashMap<>();
        for (Slot s : menu.slots) {
            if (s.container == null || s.container instanceof Inventory || s.container instanceof CraftingContainer || s.isFake()) continue;
            groups.computeIfAbsent(s.container, k -> new ArrayList<>()).add(s);
        }
        List<Slot> best = List.of();
        for (List<Slot> g : groups.values()) if (g.size() > best.size()) best = g;
        if (best.size() < MIN_SIZE) return List.of();
        for (Slot s : best) if (s.hasItem() && !s.mayPickup(player)) return List.of();
        return best;
    }

    /** True if this item has things inside it that can be sorted (shulker box, bundle, other mods' boxes). */
    static boolean holdsItems(ItemStack stack) {
        ItemContainerContents box = stack.get(DataComponents.CONTAINER);
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return box != null && box.nonEmptyItemCopyStream().findAny().isPresent() || bundle != null && !bundle.isEmpty();
    }

    /** Sorts what's inside a shulker box or bundle item. Returns true if anything moved. */
    static boolean sortInside(ItemStack stack, int mode) {
        boolean changed = false;
        ItemContainerContents box = stack.get(DataComponents.CONTAINER);
        if (box != null) {
            List<ItemStack> in = new ArrayList<>(box.allItemsCopyStream().toList());
            List<ItemStack> was = in.stream().map(ItemStack::copy).toList();
            sort(listCells(in), true, mode);
            if (!ItemStack.listMatches(was, in)) {
                stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(in));
                changed = true;
            }
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null && !bundle.isEmpty()) {
            List<ItemStack> in = new ArrayList<>(bundle.itemCopyStream().toList());
            List<ItemStack> was = in.stream().map(ItemStack::copy).toList();
            sort(listCells(in), true, mode);
            if (!ItemStack.listMatches(was, in)) {
                stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(
                        in.stream().filter(s -> !s.isEmpty()).map(ItemStackTemplate::fromNonEmptyStack).toList()));
                changed = true;
            }
        }
        return changed;
    }

    private static Cells listCells(List<ItemStack> list) {
        return new Cells() {
            @Override public int size() { return list.size(); }
            @Override public ItemStack get(int i) { return list.get(i); }
            @Override public void set(int i, ItemStack s) { list.set(i, s); }
        };
    }
}
