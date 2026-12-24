package net.anas.maxenchantmod;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.anas.maxenchantmod.network.ActionPayload;
import net.anas.maxenchantmod.network.EnchantRequestPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Max Enchant 2.0: no menu. J, Shift+J, a few optional keys and /maxenchant (no cheats needed).
 * Everything runs on the server, which checks permissions and the config.
 */
public class MaxEnchant implements ModInitializer {
    private static final String TAG = "[Max Enchant] ";

    /** One slot changed by an action, so Undo can put it back. */
    private record Change(int slot, ItemStack before, ItemStack after) {}

    private static final Map<UUID, ArrayDeque<List<Change>>> UNDO = new HashMap<>();
    private static final Map<UUID, Map<Holder<Enchantment>, Integer>> LAST = new HashMap<>();
    private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();

    @Override
    public void onInitialize() {
        EnchantRules.load();
        Presets.load();
        PayloadTypeRegistry.serverboundPlay().register(EnchantRequestPayload.TYPE, EnchantRequestPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ActionPayload.TYPE, ActionPayload.CODEC);

        // 1.0 clients still work: their J press arrives as this.
        ServerPlayNetworking.registerGlobalReceiver(EnchantRequestPayload.TYPE, (p, ctx) -> ctx.server().execute(() -> action(ctx.player(), ActionPayload.HELD, true)));
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (p, ctx) -> ctx.server().execute(() -> action(ctx.player(), p.action(), true)));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
            UUID id = h.player.getUUID();
            s.execute(() -> { UNDO.remove(id); LAST.remove(id); COOLDOWN.remove(id); });
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0 || EnchantRules.INSTANCE.autoMax.isEmpty()) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!EnchantRules.INSTANCE.autoMax.contains(p.getUUID().toString()) || !canUse(server, p)) continue;
                ItemStack held = p.getMainHandItem();
                if (!Enchanter.isGear(held)) continue;
                ItemStack before = held.copy();
                int n = Enchanter.maxAll(held, p.level().registryAccess());
                if (n > 0) {
                    remember(p, List.of(new Change(p.getInventory().getSelectedSlot(), before, held.copy())));
                    done(p, "Auto max: " + n + (n == 1 ? " enchantment" : " enchantments"));
                }
            }
        });

        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> d.register(Commands.literal("maxenchant")
                .executes(c -> act(c, ActionPayload.HELD))
                .then(Commands.literal("gear").executes(c -> act(c, ActionPayload.GEAR)))
                .then(Commands.literal("inventory").executes(c -> act(c, ActionPayload.INVENTORY)))
                .then(Commands.literal("undo").executes(c -> act(c, ActionPayload.UNDO)))
                .then(Commands.literal("repeat").executes(c -> act(c, ActionPayload.REPEAT)))
                .then(Commands.literal("copy").executes(c -> act(c, ActionPayload.COPY)))
                .then(Commands.literal("clear").executes(c -> player(c, MaxEnchant::clear)))
                .then(Commands.literal("auto").executes(c -> player(c, MaxEnchant::toggleAuto)))
                .then(Commands.literal("set").then(Commands.argument("enchantment", ResourceArgument.resource(ctx, Registries.ENCHANTMENT))
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 255)).executes(c -> {
                            Holder.Reference<Enchantment> h = ResourceArgument.getEnchantment(c, "enchantment");
                            int lv = IntegerArgumentType.getInteger(c, "level");
                            return player(c, p -> setOne(p, h, lv));
                        }))))
                .then(Commands.literal("preset")
                        .then(Commands.literal("list").executes(c -> player(c, MaxEnchant::listPresets)))
                        .then(Commands.literal("save").then(Commands.argument("name", StringArgumentType.word())
                                .executes(c -> player(c, p -> savePreset(p, StringArgumentType.getString(c, "name"))))))
                        .then(Commands.literal("apply").then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Presets.names(), b))
                                .executes(c -> player(c, p -> applyPreset(p, StringArgumentType.getString(c, "name"))))))
                        .then(Commands.literal("delete").then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Presets.names(), b))
                                .executes(c -> player(c, p -> {
                                    String n = StringArgumentType.getString(c, "name");
                                    boolean had = Presets.remove(n);
                                    tell(p, TAG + (had ? "Deleted preset \"" + n + "\"." : "There's no preset called \"" + n + "\"."), had ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
                                })))))
                .then(Commands.literal("settings").executes(c -> player(c, MaxEnchant::settings)))
                .then(Commands.literal("help").executes(c -> player(c, MaxEnchant::help)))
                .then(Commands.literal("exclude").then(Commands.argument("enchantment", ResourceArgument.resource(ctx, Registries.ENCHANTMENT))
                        .executes(c -> admin(c, r -> {
                            String id = ResourceArgument.getEnchantment(c, "enchantment").key().identifier().toString();
                            if (!r.isExcluded(id)) r.exclude.add(id);
                            return "J won't add " + id + " any more.";
                        }))))
                .then(Commands.literal("include").then(Commands.argument("enchantment", ResourceArgument.resource(ctx, Registries.ENCHANTMENT))
                        .executes(c -> admin(c, r -> {
                            String id = ResourceArgument.getEnchantment(c, "enchantment").key().identifier().toString();
                            r.exclude.removeIf(s -> EnchantRules.normalize(s).equals(id));
                            if (!r.whitelist.isEmpty() && r.check(id, false) != null && !r.whitelist.contains(id)) r.whitelist.add(id);
                            return "J adds " + id + " again.";
                        }))))
                .then(Commands.literal("curses").then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> admin(c, r -> {
                    r.includeCurses = BoolArgumentType.getBool(c, "on");
                    return r.includeCurses ? "J adds curses too." : "J leaves curses out.";
                }))))
                .then(Commands.literal("clashing").then(Commands.argument("skip", BoolArgumentType.bool()).executes(c -> admin(c, r -> {
                    r.skipClashing = BoolArgumentType.getBool(c, "skip");
                    return r.skipClashing ? "J skips enchantments that clash (like Smite when Sharpness is on)." : "J adds every fitting enchantment, even ones that clash (like 1.0).";
                }))))
                .then(Commands.literal("cap").then(Commands.argument("level", IntegerArgumentType.integer(1, 255)).executes(c -> admin(c, r -> {
                    r.levelCap = IntegerArgumentType.getInteger(c, "level");
                    return "J adds levels up to " + r.levelCap + ".";
                }))))
                .then(Commands.literal("reload").executes(c -> {
                    if (!isAdminSource(c)) return 0;
                    String problem = EnchantRules.load();
                    Presets.load();
                    c.getSource().sendSystemMessage(Component.literal(TAG + (problem == null ? "Reloaded maxenchant.json."
                            : "maxenchant.json has a mistake, so the old settings are kept: " + problem)).withStyle(problem == null ? ChatFormatting.GREEN : ChatFormatting.RED));
                    return 1;
                }))));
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

    // ---------- messages ----------

    private static void tell(ServerPlayer p, String msg, ChatFormatting color) {
        p.sendSystemMessage(Component.literal(msg).withStyle(color));
    }

    private static void bar(ServerPlayer p, String msg, ChatFormatting color) {
        p.sendSystemMessage(Component.literal(msg).withStyle(color), true);
    }

    /** Success: message above the hotbar, sound and particles (each can be turned off). */
    private static void done(ServerPlayer p, String msg) {
        EnchantRules r = EnchantRules.INSTANCE;
        if (r.messages) bar(p, "\u2726 " + msg, ChatFormatting.GREEN);
        if (r.soundAndParticles) {
            ServerLevel level = p.level();
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            level.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.2, p.getZ(), 40, 0.5, 0.6, 0.5, 1.0);
        }
        if (r.logActions) System.out.println(TAG + p.getName().getString() + ": " + msg);
    }

    // ---------- actions ----------

    private static int act(CommandContext<CommandSourceStack> c, int action) {
        ServerPlayer p = c.getSource().getPlayer();
        if (p == null) return 0;
        action(p, action, false);
        return 1;
    }

    private interface PlayerBody { void run(ServerPlayer p) throws Exception; }

    private static int player(CommandContext<CommandSourceStack> c, PlayerBody body) {
        ServerPlayer p = c.getSource().getPlayer();
        if (p == null) return 0;
        if (!canUse(c.getSource().getServer(), p)) { refuse(p); return 0; }
        try {
            body.run(p);
        } catch (Exception e) {
            tell(p, TAG + e.getMessage(), ChatFormatting.RED);
        }
        return 1;
    }

    private static void refuse(ServerPlayer p) {
        tell(p, TAG + ("creative".equals(EnchantRules.INSTANCE.whoCanUse)
                ? "You need to be in creative mode to use this here." : "Only operators can use this here."), ChatFormatting.RED);
    }

    static void action(ServerPlayer p, int action, boolean fromKey) {
        MinecraftServer s = p.level().getServer();
        if (!canUse(s, p)) { refuse(p); return; }
        if (fromKey) {
            int now = s.getTickCount();
            Integer last = COOLDOWN.get(p.getUUID());
            if (last != null && now - last < EnchantRules.INSTANCE.cooldownTicks) return;
            COOLDOWN.put(p.getUUID(), now);
        }
        if (action == ActionPayload.SHIFT) action = "inventory".equals(EnchantRules.INSTANCE.shiftJ) ? ActionPayload.INVENTORY : ActionPayload.GEAR;
        switch (action) {
            case ActionPayload.HELD -> held(p);
            case ActionPayload.GEAR -> batch(p, new int[]{Slots.MAIN_HAND, Slots.OFF_HAND, Slots.HEAD, Slots.CHEST, Slots.LEGS, Slots.FEET}, "gear");
            case ActionPayload.INVENTORY -> {
                int[] slots = new int[36 + 5];
                for (int i = 0; i < 36; i++) slots[i] = i;
                System.arraycopy(new int[]{Slots.OFF_HAND, Slots.HEAD, Slots.CHEST, Slots.LEGS, Slots.FEET}, 0, slots, 36, 5);
                batch(p, slots, "inventory");
            }
            case ActionPayload.UNDO -> undo(p);
            case ActionPayload.REPEAT -> repeat(p);
            case ActionPayload.COPY -> copy(p);
            default -> { }
        }
    }

    private static HolderLookup.Provider regs(ServerPlayer p) { return p.level().registryAccess(); }

    /** The main-hand slot as an inventory slot number, so undo finds it even after switching hotbar slots. */
    private static int handSlot(ServerPlayer p) { return p.getInventory().getSelectedSlot(); }

    private static void held(ServerPlayer p) {
        ItemStack stack = p.getMainHandItem();
        if (stack.isEmpty()) { bar(p, "Hold an item first.", ChatFormatting.YELLOW); return; }
        int slot = handSlot(p);
        if (stack.is(Items.BOOK)) {
            if (!EnchantRules.INSTANCE.enchantBooks) { bar(p, "Books are turned off in the settings.", ChatFormatting.YELLOW); return; }
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            int n = Enchanter.maxAll(book, regs(p));
            if (n == 0) { bar(p, "No enchantments are allowed for books.", ChatFormatting.YELLOW); return; }
            List<Change> changes = new ArrayList<>();
            ItemStack before = stack.copy();
            if (stack.getCount() == 1) {
                p.getInventory().setItem(slot, book);
                changes.add(new Change(slot, before, book.copy()));
            } else {
                stack.shrink(1);
                changes.add(new Change(slot, before, stack.copy()));
                if (p.getInventory().add(book)) {
                    for (int i = 0; i < 36; i++) {
                        if (ItemStack.isSameItemSameComponents(p.getInventory().getItem(i), book)) { changes.add(new Change(i, ItemStack.EMPTY, book.copy())); break; }
                    }
                } else {
                    p.drop(book, false);
                }
            }
            remember(p, changes);
            LAST.put(p.getUUID(), asMap(EnchantmentHelper.getEnchantmentsForCrafting(book)));
            done(p, "Made an enchanted book with " + n + " enchantments!");
            return;
        }
        ItemStack before = stack.copy();
        int n = Enchanter.maxAll(stack, regs(p));
        if (n == 0) {
            bar(p, EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty() ? "This item can't hold any of the allowed enchantments." : "This item is already maxed.", ChatFormatting.YELLOW);
            return;
        }
        p.getInventory().setItem(slot, stack);
        remember(p, List.of(new Change(slot, before, stack.copy())));
        LAST.put(p.getUUID(), asMap(EnchantmentHelper.getEnchantmentsForCrafting(stack)));
        done(p, "Applied " + n + " max " + (n == 1 ? "enchantment" : "enchantments") + "!");
    }

    private static void batch(ServerPlayer p, int[] slots, String what) {
        List<Change> changes = new ArrayList<>();
        int items = 0, total = 0;
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (int slot : slots) {
            int real = slot == Slots.MAIN_HAND ? handSlot(p) : slot;
            if (!seen.add(real)) continue;
            ItemStack stack = Slots.get(p, real);
            if (!Enchanter.isGear(stack)) continue;
            ItemStack before = stack.copy();
            int n = Enchanter.maxAll(stack, regs(p));
            if (n == 0) continue;
            Slots.set(p, real, stack);
            changes.add(new Change(real, before, stack.copy()));
            items++;
            total += n;
        }
        if (items == 0) {
            bar(p, "gear".equals(what) ? "Your armor and hands are already maxed (or empty)." : "Everything you carry is already maxed.", ChatFormatting.YELLOW);
            return;
        }
        remember(p, changes);
        done(p, "Maxed " + items + (items == 1 ? " item" : " items") + " (" + total + " enchantments)");
    }

    private static void remember(ServerPlayer p, List<Change> changes) {
        ArrayDeque<List<Change>> q = UNDO.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        q.push(changes);
        while (q.size() > EnchantRules.INSTANCE.undoSteps) q.removeLast();
    }

    private static void undo(ServerPlayer p) {
        ArrayDeque<List<Change>> q = UNDO.get(p.getUUID());
        if (q == null || q.isEmpty()) { bar(p, "Nothing to undo.", ChatFormatting.YELLOW); return; }
        List<Change> changes = q.pop();
        int restored = 0;
        for (Change ch : changes) {
            int slot = find(p, ch.slot(), ch.after());
            if (slot < 0) continue;
            ItemStack cur = Slots.get(p, slot);
            ItemStack back = ch.before().isEmpty() ? ItemStack.EMPTY
                    : ch.before().copyWithCount(Math.max(1, ch.before().getCount() - ch.after().getCount() + cur.getCount()));
            Slots.set(p, slot, back);
            restored++;
        }
        if (restored == 0) bar(p, "Couldn't undo: those items were changed or moved away.", ChatFormatting.YELLOW);
        else done(p, "Undid the last change" + (restored < changes.size() ? " (" + (changes.size() - restored) + " items had moved)" : ""));
    }

    /** Where the changed item is now: its old slot if it's still there, otherwise anywhere in the inventory. */
    private static int find(ServerPlayer p, int slot, ItemStack after) {
        if (ItemStack.isSameItemSameComponents(Slots.get(p, slot), after)) return slot;
        for (int i = 0; i < 36; i++) if (ItemStack.isSameItemSameComponents(Slots.get(p, i), after)) return i;
        for (int e : new int[]{Slots.OFF_HAND, Slots.HEAD, Slots.CHEST, Slots.LEGS, Slots.FEET}) {
            if (ItemStack.isSameItemSameComponents(Slots.get(p, e), after)) return e;
        }
        return -1;
    }

    private static Map<Holder<Enchantment>, Integer> asMap(ItemEnchantments en) {
        Map<Holder<Enchantment>, Integer> m = new LinkedHashMap<>();
        for (var e : en.entrySet()) m.put(e.getKey(), e.getIntValue());
        return m;
    }

    /** Puts a set of enchantments on the held item and reports what happened. */
    private static void putOnHeld(ServerPlayer p, Map<Holder<Enchantment>, Integer> wanted, String label) {
        ItemStack stack = p.getMainHandItem();
        if (stack.isEmpty()) { bar(p, "Hold an item first.", ChatFormatting.YELLOW); return; }
        boolean wasBook = stack.is(Items.BOOK) && stack.getCount() == 1;
        if (wasBook) stack = stack.transmuteCopy(Items.ENCHANTED_BOOK, 1);
        ItemStack before = p.getMainHandItem().copy();
        List<String> skipped = new ArrayList<>();
        int n = Enchanter.addAll(stack, wanted, skipped);
        if (!skipped.isEmpty()) {
            tell(p, TAG + "Skipped: " + String.join(", ", skipped.subList(0, Math.min(6, skipped.size())))
                    + (skipped.size() > 6 ? " and " + (skipped.size() - 6) + " more" : ""), ChatFormatting.YELLOW);
        }
        if (n == 0) { bar(p, "Nothing changed: the item already has these (or they don't fit).", ChatFormatting.YELLOW); return; }
        int slot = handSlot(p);
        p.getInventory().setItem(slot, stack);
        remember(p, List.of(new Change(slot, before, stack.copy())));
        LAST.put(p.getUUID(), asMap(EnchantmentHelper.getEnchantmentsForCrafting(stack)));
        done(p, label + ": " + n + (n == 1 ? " enchantment" : " enchantments"));
    }

    private static void repeat(ServerPlayer p) {
        Map<Holder<Enchantment>, Integer> last = LAST.get(p.getUUID());
        if (last == null || last.isEmpty()) { bar(p, "Enchant something first, then repeat it on another item.", ChatFormatting.YELLOW); return; }
        putOnHeld(p, last, "Repeated");
    }

    private static void copy(ServerPlayer p) {
        ItemStack from = p.getOffhandItem();
        ItemEnchantments en = EnchantmentHelper.getEnchantmentsForCrafting(from);
        if (from.isEmpty() || en.isEmpty()) { bar(p, "Hold the item to copy from in your off hand.", ChatFormatting.YELLOW); return; }
        putOnHeld(p, asMap(en), "Copied");
    }

    private static void clear(ServerPlayer p) {
        ItemStack stack = p.getMainHandItem();
        if (stack.isEmpty() || EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty()) { bar(p, "This item has no enchantments.", ChatFormatting.YELLOW); return; }
        ItemStack before = stack.copy();
        EnchantmentHelper.setEnchantments(stack, ItemEnchantments.EMPTY);
        int slot = handSlot(p);
        p.getInventory().setItem(slot, stack);
        remember(p, List.of(new Change(slot, before, stack.copy())));
        done(p, "Removed every enchantment (/maxenchant undo puts them back)");
    }

    private static void toggleAuto(ServerPlayer p) {
        String id = p.getUUID().toString();
        boolean on = !EnchantRules.INSTANCE.autoMax.remove(id);
        if (on) EnchantRules.INSTANCE.autoMax.add(id);
        EnchantRules.save();
        tell(p, TAG + "Auto max is " + (on ? "on: whatever gear you hold gets maxed automatically." : "off."), ChatFormatting.GREEN);
    }

    private static void setOne(ServerPlayer p, Holder<Enchantment> h, int level) {
        ItemStack stack = p.getMainHandItem();
        if (stack.isEmpty()) { bar(p, "Hold an item first.", ChatFormatting.YELLOW); return; }
        String id = Enchanter.id(h);
        if (level > 0 && EnchantRules.INSTANCE.isExcluded(id)) { tell(p, TAG + h.value().description().getString() + " is excluded on this world.", ChatFormatting.RED); return; }
        if (stack.is(Items.BOOK) && stack.getCount() == 1) stack = stack.transmuteCopy(Items.ENCHANTED_BOOK, 1);
        if (level > 0 && !Enchanter.fits(h, stack)) {
            tell(p, TAG + h.value().description().getString() + " doesn't fit this item (turn on allowAnyItem in the config to allow it).", ChatFormatting.RED);
            return;
        }
        ItemStack before = p.getMainHandItem().copy();
        Enchanter.set(stack, h, level);
        int slot = handSlot(p);
        p.getInventory().setItem(slot, stack);
        remember(p, List.of(new Change(slot, before, stack.copy())));
        int real = EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(h);
        done(p, level <= 0 ? "Removed " + h.value().description().getString()
                : h.value().description().getString() + " set to " + real + (real < level ? " (the cap is " + real + ")" : ""));
    }

    // ---------- presets ----------

    private static void savePreset(ServerPlayer p, String name) {
        ItemEnchantments en = EnchantmentHelper.getEnchantmentsForCrafting(p.getMainHandItem());
        if (en.isEmpty()) { bar(p, "Hold an enchanted item to save its enchantments.", ChatFormatting.YELLOW); return; }
        Map<String, Integer> m = new LinkedHashMap<>();
        for (var e : en.entrySet()) m.put(Enchanter.id(e.getKey()), e.getIntValue());
        Presets.put(name, m);
        tell(p, TAG + "Saved preset \"" + name.toLowerCase(java.util.Locale.ROOT) + "\" with " + m.size() + " enchantments. Use /maxenchant preset apply " + name.toLowerCase(java.util.Locale.ROOT), ChatFormatting.GREEN);
    }

    private static void applyPreset(ServerPlayer p, String name) {
        Map<String, Integer> m = Presets.get(name);
        if (m == null) { tell(p, TAG + "There's no preset called \"" + name + "\". /maxenchant preset list shows them.", ChatFormatting.RED); return; }
        HolderLookup.RegistryLookup<Enchantment> reg = regs(p).lookupOrThrow(Registries.ENCHANTMENT);
        Map<Holder<Enchantment>, Integer> wanted = new LinkedHashMap<>();
        for (var e : m.entrySet()) {
            Identifier rl = Identifier.tryParse(e.getKey());
            if (rl == null) continue;
            Optional<Holder.Reference<Enchantment>> h = reg.get(ResourceKey.create(Registries.ENCHANTMENT, rl));
            h.ifPresent(ref -> wanted.put(ref, e.getValue()));
        }
        putOnHeld(p, wanted, "Preset " + name);
    }

    private static void listPresets(ServerPlayer p) {
        List<String> names = new ArrayList<>();
        Presets.names().forEach(names::add);
        tell(p, names.isEmpty() ? TAG + "No presets yet. Hold an enchanted item and use /maxenchant preset save <name>."
                : TAG + "Presets: " + String.join(", ", names), names.isEmpty() ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
    }

    // ---------- settings ----------

    private static boolean isAdminSource(CommandContext<CommandSourceStack> c) {
        ServerPlayer p = c.getSource().getPlayer();
        if (p == null || isAdmin(c.getSource().getServer(), p)) return true;
        tell(p, TAG + "Only the world owner or an operator can change settings.", ChatFormatting.RED);
        return false;
    }

    private interface Edit { String apply(EnchantRules r) throws Exception; }

    private static int admin(CommandContext<CommandSourceStack> c, Edit edit) {
        if (!isAdminSource(c)) return 0;
        try {
            String msg = edit.apply(EnchantRules.INSTANCE);
            EnchantRules.INSTANCE.sanitized();
            EnchantRules.save();
            c.getSource().sendSystemMessage(Component.literal(TAG + msg).withStyle(ChatFormatting.GREEN));
        } catch (Exception e) {
            c.getSource().sendSystemMessage(Component.literal(TAG + e.getMessage()).withStyle(ChatFormatting.RED));
        }
        return 1;
    }

    private static void settings(ServerPlayer p) {
        EnchantRules r = EnchantRules.INSTANCE;
        tell(p, "Max Enchant 2.0", ChatFormatting.GOLD);
        String[][] rows = {
                {"Adds", (r.whitelist.isEmpty() ? "every enchantment" : r.whitelist.size() + " enchantments on the whitelist")
                        + (r.includeModdedEnchantments ? " + other mods'" : "")},
                {"Excluded", r.exclude.isEmpty() ? "none" : String.join(", ", r.exclude)},
                {"Curses", r.includeCurses ? "added" : "left out"},
                {"Clashing enchantments", r.skipClashing ? "skipped" : "added anyway (like 1.0)"},
                {"Silk Touch / Fortune", r.silkTouchOrFortune},
                {"Level cap", String.valueOf(r.levelCap) + (r.perEnchantCap.isEmpty() ? "" : " (" + r.perEnchantCap.size() + " with their own)")},
                {"Shift+J", "inventory".equals(r.shiftJ) ? "whole inventory" : "armor and both hands"},
                {"Who can use it", r.whoCanUse},
                {"Auto max (you)", r.autoMax.contains(p.getUUID().toString()) ? "on" : "off"}};
        for (String[] row : rows) {
            p.sendSystemMessage(Component.literal(row[0] + ": ").withStyle(ChatFormatting.GRAY).append(Component.literal(row[1]).withStyle(ChatFormatting.WHITE)));
        }
        tell(p, "Edit config/maxenchant.json (guide: config/maxenchant-help.txt), then /maxenchant reload.", ChatFormatting.GRAY);
    }

    private static void help(ServerPlayer p) {
        String[][] rows = {
                {"J", "max enchant your held item"},
                {"Shift+J", "max enchant your armor and both hands"},
                {"/maxenchant inventory", "max enchant everything you carry"},
                {"/maxenchant undo", "undo the last change"},
                {"/maxenchant repeat", "put your last enchantments on the held item"},
                {"/maxenchant copy", "copy enchantments from your off hand to your main hand"},
                {"/maxenchant set <enchantment> <level>", "one enchantment at any level (0 removes)"},
                {"/maxenchant clear", "remove all enchantments"},
                {"/maxenchant auto", "auto max whatever you hold"},
                {"/maxenchant preset save|apply|delete <name>", "saved enchantment sets"},
                {"/maxenchant settings", "show the settings"}};
        tell(p, "Max Enchant (no cheats needed; extra keys can be set in Controls)", ChatFormatting.GOLD);
        for (String[] row : rows) {
            p.sendSystemMessage(Component.literal(row[0]).withStyle(ChatFormatting.AQUA).append(Component.literal(" - " + row[1]).withStyle(ChatFormatting.GRAY)));
        }
    }
}
