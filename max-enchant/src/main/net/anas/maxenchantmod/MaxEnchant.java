package net.anas.maxenchantmod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.anas.maxenchantmod.network.EnchantPayload;
import net.anas.maxenchantmod.network.EnchantRequestPayload;
import net.anas.maxenchantmod.network.QuickPayload;
import net.anas.maxenchantmod.network.RulesEditPayload;
import net.anas.maxenchantmod.network.RulesPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Server side: checks permissions and rules, then changes enchantments. Never trusts the client's levels. */
public class MaxEnchant implements ModInitializer {
    public static final Random RANDOM = new Random();

    @Override
    public void onInitialize() {
        EnchantRules.load();
        PayloadTypeRegistry.serverboundPlay().register(EnchantRequestPayload.TYPE, EnchantRequestPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EnchantPayload.TYPE, EnchantPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(QuickPayload.TYPE, QuickPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RulesEditPayload.TYPE, RulesEditPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RulesPayload.TYPE, RulesPayload.CODEC);

        // 1.0 clients (J key)
        ServerPlayNetworking.registerGlobalReceiver(EnchantRequestPayload.TYPE, (p, ctx) -> ctx.server().execute(() ->
                quick(ctx.server(), ctx.player(), new QuickPayload(QuickPayload.MAX, Slots.MAIN_HAND, 0))));
        ServerPlayNetworking.registerGlobalReceiver(QuickPayload.TYPE, (p, ctx) -> ctx.server().execute(() -> quick(ctx.server(), ctx.player(), p)));
        ServerPlayNetworking.registerGlobalReceiver(EnchantPayload.TYPE, (p, ctx) -> ctx.server().execute(() -> enchant(ctx.server(), ctx.player(), p)));
        ServerPlayNetworking.registerGlobalReceiver(RulesEditPayload.TYPE, (p, ctx) -> ctx.server().execute(() -> rules(ctx.server(), ctx.player(), p)));
        ServerPlayConnectionEvents.JOIN.register((h, s, server) -> server.execute(() -> status(server, h.player)));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0 || EnchantRules.INSTANCE.autoMax.isEmpty()) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!EnchantRules.INSTANCE.autoMax.contains(p.getUUID().toString()) || !canUse(server, p)) continue;
                ItemStack held = p.getMainHandItem();
                if (!held.isEmpty() && held.isEnchantable() && !held.is(Items.BOOK)) {
                    int n = maxAll(held, p.level().registryAccess(), 0);
                    if (n > 0) p.sendSystemMessage(Component.literal("\u2726 Auto max: " + n + " enchantments").withStyle(ChatFormatting.GREEN), true);
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, ctx, env) -> dispatcher.register(Commands.literal("maxenchant")
                .executes(c -> command(c.getSource().getPlayer(), "max", null, 0))
                .then(Commands.literal("clear").executes(c -> command(c.getSource().getPlayer(), "clear", null, 0)))
                .then(Commands.literal("auto").executes(c -> command(c.getSource().getPlayer(), "auto", null, 0)))
                .then(Commands.literal("set").then(Commands.argument("enchantment", ResourceArgument.resource(ctx, Registries.ENCHANTMENT))
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 255))
                                .executes(c -> command(c.getSource().getPlayer(), "set", ResourceArgument.getEnchantment(c, "enchantment"),
                                        IntegerArgumentType.getInteger(c, "level"))))))));
    }

    // ---------- permissions ----------

    static boolean isAdmin(MinecraftServer s, ServerPlayer p) {
        return s.isSingleplayerOwner(p.nameAndId()) || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    static boolean canUse(MinecraftServer s, ServerPlayer p) {
        if (isAdmin(s, p)) return true;
        return switch (EnchantRules.INSTANCE.whoCanUse) {
            case "operators" -> false;
            case "creative" -> p.isCreative();
            default -> true;
        };
    }

    private static boolean check(MinecraftServer s, ServerPlayer p) {
        if (canUse(s, p)) return true;
        p.sendSystemMessage(Component.literal("[Max Enchant] " + ("creative".equals(EnchantRules.INSTANCE.whoCanUse)
                ? "You need to be in creative mode to use this here." : "Only operators can use this here.")).withStyle(ChatFormatting.RED));
        return false;
    }

    static void status(MinecraftServer s, ServerPlayer p) {
        ServerPlayNetworking.send(p, new RulesPayload(EnchantRules.INSTANCE.toJson(), isAdmin(s, p), canUse(s, p),
                EnchantRules.INSTANCE.autoMax.contains(p.getUUID().toString())));
    }

    private static void log(ServerPlayer p, String what) {
        if (EnchantRules.INSTANCE.logActions) System.out.println("[Max Enchant] " + p.getName().getString() + " " + what);
    }

    // ---------- enchanting ----------

    static String id(Holder<Enchantment> h) {
        return h.unwrapKey().map(k -> k.identifier().toString()).orElse("?");
    }

    /** A book becomes an enchanted book so it can hold enchantments. */
    private static ItemStack prepare(ItemStack stack) {
        return stack.is(Items.BOOK) ? stack.transmuteCopy(Items.ENCHANTED_BOOK, stack.getCount()) : stack;
    }

    private static boolean fits(Holder<Enchantment> h, ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK) || stack.is(Items.BOOK) || EnchantRules.INSTANCE.allowAnyItem || h.value().canEnchant(stack);
    }

    /** Puts every allowed, fitting enchantment on the item at its highest allowed level, without clashes. silk: 0 random, 1 Silk Touch, 2 Fortune. */
    public static int maxAll(ItemStack stack, HolderLookup.Provider regs, int silk) {
        EnchantRules r = EnchantRules.INSTANCE;
        boolean useSilk = silk == 1 || (silk == 0 && RANDOM.nextBoolean());
        List<Holder.Reference<Enchantment>> all = new ArrayList<>(regs.lookupOrThrow(Registries.ENCHANTMENT).listElements().toList());
        all.sort(java.util.Comparator.comparingInt((Holder.Reference<Enchantment> h) -> Priority.rank(id(h))).thenComparing(MaxEnchant::id));
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        List<Holder<Enchantment>> kept = new ArrayList<>();
        for (Holder.Reference<Enchantment> h : all) {
            String id = id(h);
            if (r.check(id, h.is(EnchantmentTags.CURSE)) != null || !fits(h, stack)) continue;
            if (id.equals("minecraft:silk_touch") && !useSilk) continue;
            if (id.equals("minecraft:fortune") && useSilk) continue;
            if (kept.stream().anyMatch(k -> !Enchantment.areCompatible(k, h))) continue;
            m.set(h, Math.min(r.capFor(id), Math.max(1, h.value().getMaxLevel())));
            kept.add(h);
        }
        EnchantmentHelper.setEnchantments(stack, m.toImmutable());
        return kept.size();
    }

    private static void quick(MinecraftServer s, ServerPlayer p, QuickPayload q) {
        if (q.action() == QuickPayload.AUTO_ON || q.action() == QuickPayload.AUTO_OFF) {
            if (!check(s, p)) return;
            if (q.action() == QuickPayload.AUTO_ON) EnchantRules.INSTANCE.autoMax.add(p.getUUID().toString());
            else EnchantRules.INSTANCE.autoMax.remove(p.getUUID().toString());
            EnchantRules.save();
            p.sendSystemMessage(Component.literal("[Max Enchant] Auto max for your held item is " + (q.action() == QuickPayload.AUTO_ON ? "on" : "off") + ".")
                    .withStyle(ChatFormatting.GREEN));
            status(s, p);
            return;
        }
        if (!check(s, p)) return;
        ItemStack stack = Slots.get(p, q.slot());
        if (stack.isEmpty()) {
            p.sendSystemMessage(Component.literal("[Max Enchant] There's no item in " + Slots.name(q.slot()) + ".").withStyle(ChatFormatting.RED), true);
            return;
        }
        stack = prepare(stack);
        if (q.action() == QuickPayload.CLEAR) {
            EnchantmentHelper.setEnchantments(stack, ItemEnchantments.EMPTY);
            Slots.set(p, q.slot(), stack);
            p.sendSystemMessage(Component.literal("\u2726 Removed all enchantments").withStyle(ChatFormatting.YELLOW), true);
            log(p, "cleared " + Slots.name(q.slot()));
            return;
        }
        int n = maxAll(stack, p.level().registryAccess(), q.silk());
        Slots.set(p, q.slot(), stack);
        p.sendSystemMessage(Component.literal("\u2726 Applied " + n + " max enchantments!").withStyle(ChatFormatting.GREEN), true);
        log(p, "maxed " + Slots.name(q.slot()));
    }

    private static void enchant(MinecraftServer s, ServerPlayer p, EnchantPayload payload) {
        if (!check(s, p)) return;
        EnchantRules r = EnchantRules.INSTANCE;
        HolderLookup.RegistryLookup<Enchantment> reg = p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        int items = 0;
        List<String> refused = new ArrayList<>();
        for (EnchantPayload.Target t : payload.targets()) {
            ItemStack stack = Slots.get(p, t.slot());
            if (stack.isEmpty() || t.ids().size() != t.levels().size()) continue;
            stack = prepare(stack);
            ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(t.replace() ? ItemEnchantments.EMPTY : EnchantmentHelper.getEnchantmentsForCrafting(stack));
            List<Holder<Enchantment>> kept = new ArrayList<>();
            m.keySet().forEach(kept::add);
            for (int i = 0; i < t.ids().size(); i++) {
                Identifier rl = Identifier.tryParse(t.ids().get(i));
                if (rl == null) continue;
                Optional<Holder.Reference<Enchantment>> oh = reg.get(ResourceKey.create(Registries.ENCHANTMENT, rl));
                if (oh.isEmpty()) continue;
                Holder<Enchantment> h = oh.get();
                int level = t.levels().get(i);
                if (level <= 0) { m.set(h, 0); kept.remove(h); continue; }
                String why = r.check(rl.toString(), h.is(EnchantmentTags.CURSE));
                if (why == null && !fits(h, stack)) why = "it doesn't fit this item";
                if (why == null && !r.allowIncompatible && kept.stream().anyMatch(k -> !k.equals(h) && !Enchantment.areCompatible(k, h))) why = "it clashes with another enchantment";
                if (why != null) { refused.add(h.value().description().getString() + " (" + why + ")"); continue; }
                m.set(h, Math.min(level, r.capFor(rl.toString())));
                if (!kept.contains(h)) kept.add(h);
            }
            EnchantmentHelper.setEnchantments(stack, m.toImmutable());
            Slots.set(p, t.slot(), stack);
            items++;
        }
        if (!refused.isEmpty()) {
            p.sendSystemMessage(Component.literal("[Max Enchant] Skipped: " + String.join(", ", refused.subList(0, Math.min(6, refused.size())))
                    + (refused.size() > 6 ? " and " + (refused.size() - 6) + " more" : "")).withStyle(ChatFormatting.YELLOW));
        }
        if (items > 0) {
            p.sendSystemMessage(Component.literal("\u2726 Enchanted " + items + (items == 1 ? " item" : " items")).withStyle(ChatFormatting.GREEN), true);
            log(p, "enchanted " + items + " items");
        }
    }

    private static void rules(MinecraftServer s, ServerPlayer p, RulesEditPayload payload) {
        if (!payload.json().isEmpty()) {
            if (!isAdmin(s, p)) {
                p.sendSystemMessage(Component.literal("[Max Enchant] Only operators can change the rules.").withStyle(ChatFormatting.RED));
            } else {
                try {
                    EnchantRules incoming = EnchantRules.fromJson(payload.json());
                    incoming.autoMax = EnchantRules.INSTANCE.autoMax;
                    EnchantRules.INSTANCE = incoming;
                    EnchantRules.save();
                    p.sendSystemMessage(Component.literal("[Max Enchant] Rules saved.").withStyle(ChatFormatting.GREEN));
                    log(p, "changed the rules");
                    for (ServerPlayer other : s.getPlayerList().getPlayers()) status(s, other);
                    return;
                } catch (Exception e) {
                    p.sendSystemMessage(Component.literal("[Max Enchant] Couldn't save: " + e.getMessage()).withStyle(ChatFormatting.RED));
                }
            }
        }
        status(s, p);
    }

    private static int command(ServerPlayer p, String what, Holder.Reference<Enchantment> ench, int level) {
        if (p == null) return 0;
        MinecraftServer s = p.level().getServer();
        switch (what) {
            case "max" -> quick(s, p, new QuickPayload(QuickPayload.MAX, Slots.MAIN_HAND, 0));
            case "clear" -> quick(s, p, new QuickPayload(QuickPayload.CLEAR, Slots.MAIN_HAND, 0));
            case "auto" -> quick(s, p, new QuickPayload(EnchantRules.INSTANCE.autoMax.contains(p.getUUID().toString())
                    ? QuickPayload.AUTO_OFF : QuickPayload.AUTO_ON, Slots.MAIN_HAND, 0));
            case "set" -> enchant(s, p, new EnchantPayload(List.of(new EnchantPayload.Target(Slots.MAIN_HAND, false,
                    List.of(id(ench)), List.of(level)))));
            default -> { }
        }
        return 1;
    }
}
