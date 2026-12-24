package net.anas.maxenchantmod.client;

import net.anas.maxenchantmod.Priority;
import net.anas.maxenchantmod.Slots;
import net.anas.maxenchantmod.network.EnchantPayload;
import net.anas.maxenchantmod.network.EnchantRequestPayload;
import net.anas.maxenchantmod.network.QuickPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** What J puts on an item: your picks for that kind of item, or a clash-free set of everything that fits. */
public final class JPicks {
    private static final Random R = new Random();

    private JPicks() {}

    public static String key(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    public static boolean custom(ItemStack s) { return !s.isEmpty() && Store.get().jChoices.containsKey(key(s)); }

    private static boolean usable(Catalog.Info i, ItemStack s) {
        return Rules.fits(i, s) && Rules.blocked(i) == null;
    }

    /** J's own pick: everything allowed that fits, skipping anything that clashes with a higher-priority one. */
    public static List<Catalog.Info> defaults(ItemStack s, boolean randomSilk) {
        int silk = Store.get().silk;
        boolean useSilk = silk == 1 || (silk == 0 && randomSilk && R.nextBoolean());
        List<Catalog.Info> pool = new ArrayList<>();
        for (Catalog.Info i : Catalog.all()) if (!i.curse() && usable(i, s)) pool.add(i);
        pool.sort(Comparator.comparingInt((Catalog.Info i) -> Priority.rank(i.id())).thenComparing(Catalog.Info::id));
        List<Catalog.Info> out = new ArrayList<>();
        for (Catalog.Info i : pool) {
            if (i.id().equals("minecraft:silk_touch") && !useSilk) continue;
            if (i.id().equals("minecraft:fortune") && useSilk) continue;
            if (out.stream().anyMatch(o -> !Rules.compatible(o.holder(), i.holder()))) continue;
            out.add(i);
        }
        return out;
    }

    /** The enchantments J will put on this item. */
    public static List<Catalog.Info> chosen(ItemStack s, boolean randomSilk) {
        if (s.isEmpty()) return List.of();
        List<String> picks = Store.get().jChoices.get(key(s));
        if (picks == null) return defaults(s, randomSilk);
        List<Catalog.Info> out = new ArrayList<>();
        for (String id : picks) {
            Catalog.Info i = Catalog.byId(id);
            if (i != null && usable(i, s)) out.add(i);
        }
        return out;
    }

    public static boolean isPicked(ItemStack s, String id) {
        for (Catalog.Info i : chosen(s, false)) if (i.id().equals(id)) return true;
        return false;
    }

    /** Tick or untick an enchantment for this kind of item. The first change copies J's own pick so you start from it. */
    public static void toggle(ItemStack s, String id) {
        if (s.isEmpty()) return;
        List<String> picks = Store.get().jChoices.get(key(s));
        if (picks == null) {
            picks = new ArrayList<>();
            for (Catalog.Info i : defaults(s, false)) picks.add(i.id());
            Store.get().jChoices.put(key(s), picks);
        }
        if (!picks.remove(id)) picks.add(id);
        Store.save();
    }

    public static void reset(ItemStack s) {
        if (!s.isEmpty()) Store.get().jChoices.remove(key(s));
        Store.save();
    }

    public static Map<String, Integer> levels(List<Catalog.Info> list) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Catalog.Info i : list) out.put(i.id(), Rules.maxFor(i));
        return out;
    }

    /** Puts exactly the picked enchantments on the item in this slot, at max level. */
    public static void apply(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ItemStack s = Slots.get(mc.player, slot);
        if (s.isEmpty()) return;
        if (!ClientPlayNetworking.canSend(EnchantPayload.TYPE)) {
            // A 1.0 server: it only knows "max everything in my hand".
            if (slot == Slots.MAIN_HAND && ClientPlayNetworking.canSend(EnchantRequestPayload.TYPE)) ClientPlayNetworking.send(new EnchantRequestPayload());
            return;
        }
        List<Catalog.Info> list = chosen(s, true);
        if (list.isEmpty()) {
            mc.player.sendOverlayMessage(Component.literal("Max Enchant: nothing picked for this item (Shift+J to pick)").withStyle(ChatFormatting.YELLOW));
            return;
        }
        ClientPlayNetworking.send(new EnchantPayload(List.of(EnchantScreen.targetFor(slot, levels(list), true))));
    }

    static boolean quickAvailable() { return ClientPlayNetworking.canSend(QuickPayload.TYPE); }
}
