package dev.itemgiver.client;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** A named set of items (with amounts) that can be given in one click. */
public final class Kit {
    public String name;
    public final List<ItemStack> items = new ArrayList<>();
    public int icon;

    public Kit(String name) { this.name = name; }

    public ItemStack iconStack() {
        if (items.isEmpty()) return new ItemStack(net.minecraft.world.item.Items.CHEST);
        return items.get(Math.max(0, Math.min(icon, items.size() - 1)));
    }

    public Kit copy(String newName) {
        Kit k = new Kit(newName);
        for (ItemStack s : items) k.items.add(s.copy());
        k.icon = icon;
        return k;
    }

    /** Adds items, merging into an identical stack already in the kit. */
    public void add(ItemStack stack, int count) {
        for (ItemStack s : items) {
            if (ItemStack.isSameItemSameComponents(s, stack)) {
                s.setCount(Math.min(64 * 36, s.getCount() + count));
                return;
            }
        }
        items.add(stack.copyWithCount(Math.max(1, Math.min(64 * 36, count))));
    }
}
