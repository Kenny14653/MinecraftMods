package net.anas.maxenchantmod;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** The enchanting itself. Never removes an enchantment and never lowers a level unless asked to. */
public final class Enchanter {
    private static final Random RANDOM = new Random();

    private Enchanter() {}

    public static String id(Holder<Enchantment> h) {
        return h.unwrapKey().map(k -> k.identifier().toString()).orElse("?");
    }

    /** Items worth touching in a batch: real gear, not blocks or books. */
    public static boolean isGear(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(Items.BOOK) && !stack.is(Items.ENCHANTED_BOOK)
                && (stack.has(DataComponents.ENCHANTABLE) || !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty());
    }

    static boolean fits(Holder<Enchantment> h, ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK) || EnchantRules.INSTANCE.allowAnyItem || h.value().canEnchant(stack);
    }

    private static boolean clashes(List<Holder<Enchantment>> kept, Holder<Enchantment> h) {
        if (!EnchantRules.INSTANCE.skipClashing) return false;
        for (Holder<Enchantment> k : kept) if (!k.equals(h) && !Enchantment.areCompatible(k, h)) return true;
        return false;
    }

    /** Adds every allowed, fitting enchantment at its highest allowed level. Returns how many were added or raised. */
    public static int maxAll(ItemStack stack, HolderLookup.Provider regs) {
        EnchantRules r = EnchantRules.INSTANCE;
        ItemEnchantments before = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(before);
        List<Holder<Enchantment>> kept = new ArrayList<>(before.keySet());

        boolean hasSilk = kept.stream().anyMatch(h -> id(h).equals("minecraft:silk_touch"));
        boolean hasFortune = kept.stream().anyMatch(h -> id(h).equals("minecraft:fortune"));
        boolean silk, fortune;
        switch (r.silkTouchOrFortune) {
            case "both" -> { silk = true; fortune = true; }
            case "silk_touch" -> { silk = true; fortune = hasFortune; }
            case "fortune" -> { silk = hasSilk; fortune = true; }
            default -> {
                if (hasSilk || hasFortune) { silk = hasSilk; fortune = hasFortune; }
                else { silk = RANDOM.nextBoolean(); fortune = !silk; }
            }
        }

        List<Holder.Reference<Enchantment>> all = new ArrayList<>(regs.lookupOrThrow(Registries.ENCHANTMENT).listElements().toList());
        all.sort(Comparator.comparingInt((Holder.Reference<Enchantment> h) -> Priority.rank(id(h))).thenComparing(Enchanter::id));
        int changed = 0;
        for (Holder.Reference<Enchantment> h : all) {
            String id = id(h);
            if (r.check(id, h.is(EnchantmentTags.CURSE)) != null || !fits(h, stack)) continue;
            if (id.equals("minecraft:silk_touch") && !silk) continue;
            if (id.equals("minecraft:fortune") && !fortune) continue;
            int cur = m.getLevel(h);
            if (cur == 0 && clashes(kept, h)) continue;
            int target = Math.min(r.capFor(id), Math.max(1, h.value().getMaxLevel()));
            if (cur >= target) continue;
            m.set(h, target);
            if (cur == 0) kept.add(h);
            changed++;
        }
        if (changed > 0) EnchantmentHelper.setEnchantments(stack, m.toImmutable());
        return changed;
    }

    /**
     * Puts these enchantments on the item (presets, repeat, copy). Never lowers a level.
     * Returns how many were added or raised; names of ones that couldn't go on are added to skipped.
     */
    public static int addAll(ItemStack stack, Map<Holder<Enchantment>, Integer> wanted, List<String> skipped) {
        EnchantRules r = EnchantRules.INSTANCE;
        ItemEnchantments before = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(before);
        List<Holder<Enchantment>> kept = new ArrayList<>(before.keySet());
        int changed = 0;
        for (Map.Entry<Holder<Enchantment>, Integer> e : wanted.entrySet()) {
            Holder<Enchantment> h = e.getKey();
            String why = r.isExcluded(id(h)) ? "excluded" : null;
            if (why == null && !fits(h, stack)) why = "doesn't fit";
            int cur = m.getLevel(h);
            if (why == null && cur == 0 && clashes(kept, h)) why = "clashes";
            if (why != null) {
                skipped.add(h.value().description().getString() + " (" + why + ")");
                continue;
            }
            int target = Math.max(1, Math.min(r.capFor(id(h)), e.getValue()));
            if (cur >= target) continue;
            m.set(h, target);
            if (cur == 0) kept.add(h);
            changed++;
        }
        if (changed > 0) EnchantmentHelper.setEnchantments(stack, m.toImmutable());
        return changed;
    }

    /** Sets one enchantment to exactly this level (0 removes it). */
    public static void set(ItemStack stack, Holder<Enchantment> h, int level) {
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(stack));
        m.set(h, level <= 0 ? 0 : Math.min(level, EnchantRules.INSTANCE.capFor(id(h))));
        EnchantmentHelper.setEnchantments(stack, m.toImmutable());
    }
}
