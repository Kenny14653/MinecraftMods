package net.anas.maxenchantmod.client;

import net.anas.maxenchantmod.EnchantRules;
import net.anas.maxenchantmod.network.EnchantPayload;
import net.anas.maxenchantmod.network.RulesPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

/** The server's rules as last sent to this client, plus helpers that follow them. */
public final class Rules {
    public static EnchantRules rules;
    public static boolean canEdit, canUse = true, autoMax;

    private Rules() {}

    public static void receive(RulesPayload p) {
        try { rules = EnchantRules.fromJson(p.json()); } catch (Exception e) { rules = null; }
        canEdit = p.canEdit();
        canUse = p.canUse();
        autoMax = p.autoMax();
    }

    public static boolean installed() { return ClientPlayNetworking.canSend(EnchantPayload.TYPE); }

    public static EnchantRules r() { return rules != null ? rules : new EnchantRules(); }

    /** The highest level allowed for this enchantment. */
    public static int maxFor(Catalog.Info i) {
        int game = Math.max(i.normalMax(), i.holder().value().getMaxLevel());
        return Math.max(1, Math.min(r().capFor(i.id()), game));
    }

    /** The cap the server allows, regardless of the game's max (used for typed levels and presets). */
    public static int capFor(Catalog.Info i) { return r().capFor(i.id()); }

    public static boolean fits(Catalog.Info i, ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK) || r().allowAnyItem || i.holder().value().canEnchant(stack);
    }

    public static String blocked(Catalog.Info i) { return r().check(i.id(), i.curse()); }

    public static boolean compatible(Holder<Enchantment> a, Holder<Enchantment> b) {
        return a.equals(b) || Enchantment.areCompatible(a, b);
    }
}
