package net.anas.maxlevel;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Max Level 2.0: no menu. Everything is in config/maxlevel.json and the /maxlevel command
 * (works without cheats; only the world owner or an operator can change settings).
 */
public class MaxLevel implements ModInitializer {
    private static final String TAG = "[Max Level] ";

    @Override
    public void onInitialize() {
        LevelRules g = LevelRules.read(LevelRules.globalFile());
        if (g == null && !Files.exists(LevelRules.globalFile())) {
            g = LevelRules.defaults();
            try { g.write(LevelRules.globalFile()); } catch (Exception e) { System.err.println(TAG + "Couldn't save config: " + e); }
        }
        LevelRules.active = g != null ? g : LevelRules.defaults();

        PayloadTypeRegistry.clientboundPlay().register(RulesPayload.TYPE, RulesPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            LevelRules.index(s.registryAccess());
            load(s);
            warnings(s).forEach(w -> System.out.println(TAG + w));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> s.execute(() -> send(s, handler.player)));

        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> d.register(Commands.literal("maxlevel")
                .executes(c -> run(c, this::status))
                .then(Commands.literal("help").executes(c -> run(c, this::help)))
                .then(Commands.literal("list").executes(c -> run(c, this::list)))
                .then(Commands.literal("check").executes(c -> run(c, this::check)))
                .then(Commands.literal("on").executes(c -> edit(c, r -> r.enabled = true, "Raised levels are on.")))
                .then(Commands.literal("off").executes(c -> edit(c, r -> r.enabled = false, "Raised levels are off: every enchantment uses its normal max.")))
                .then(Commands.literal("max").then(Commands.argument("level", IntegerArgumentType.integer(1, 255))
                        .executes(c -> {
                            int lv = IntegerArgumentType.getInteger(c, "level");
                            return edit(c, r -> r.globalMax = lv, "Max level is now " + lv + " for every enchantment without its own setting.");
                        })))
                .then(Commands.literal("enchant").then(Commands.argument("enchantment", ResourceArgument.resource(ctx, Registries.ENCHANTMENT))
                        .then(Commands.literal("normal").executes(c -> enchant(c, 0)))
                        .then(Commands.literal("default").executes(c -> enchant(c, -1)))
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 255))
                                .executes(c -> enchant(c, IntegerArgumentType.getInteger(c, "level"))))))
                .then(Commands.literal("safety").then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                    boolean on = BoolArgumentType.getBool(c, "on");
                    return edit(c, r -> r.safetyCaps = on, on ? "Safety caps are on." : "Safety caps are off. Lure and Quick Charge above 5 stop fishing and crossbows working, and high Multishot can lag.");
                })))
                .then(Commands.literal("modded").then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                    boolean on = BoolArgumentType.getBool(c, "on");
                    return edit(c, r -> r.includeModdedEnchantments = on, on ? "Enchantments from other mods are raised too." : "Enchantments from other mods keep their normal max.");
                })))
                .then(Commands.literal("anvil").then(Commands.argument("maxCost", IntegerArgumentType.integer(0, 39)).executes(c -> {
                    int cost = IntegerArgumentType.getInteger(c, "maxCost");
                    return edit(c, r -> r.anvilMaxCost = cost, cost == 0 ? "Anvils use normal costs again (\"Too Expensive!\" at 40 levels)."
                            : "Anvils now cost at most " + cost + " levels, so they never say \"Too Expensive!\".");
                })))
                .then(Commands.literal("clashing").then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                    boolean on = BoolArgumentType.getBool(c, "on");
                    return edit(c, r -> r.allowClashing = on, on ? "Clashing enchantments (like Sharpness and Smite) can now go together in anvils." : "Clashing enchantments are blocked again.");
                })))
                .then(Commands.literal("anyitem").then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                    boolean on = BoolArgumentType.getBool(c, "on");
                    return edit(c, r -> r.allowAnyItem = on, on ? "Any enchantment can now go on any item in anvils." : "Enchantments only go on items they fit again.");
                })))
                .then(Commands.literal("world").executes(c -> worldFile(c, true)))
                .then(Commands.literal("global").executes(c -> worldFile(c, false)))
                .then(Commands.literal("reload").executes(c -> {
                    if (!admin(c)) return 0;
                    load(c.getSource().getServer());
                    broadcast(c.getSource().getServer());
                    reply(c, Component.literal(TAG + "Reloaded " + fileName(c.getSource().getServer()) + ".").withStyle(ChatFormatting.GREEN));
                    warnings(c.getSource().getServer()).forEach(w -> reply(c, Component.literal("\u26a0 " + w).withStyle(ChatFormatting.GOLD)));
                    return 1;
                }))));
    }

    // ---------- rules and files ----------

    static Path worldFile(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("maxlevel.json"); }

    private static String fileName(MinecraftServer s) {
        return Files.exists(worldFile(s)) ? "this world's maxlevel.json" : "config/maxlevel.json";
    }

    private static void load(MinecraftServer s) {
        LevelRules own = LevelRules.read(worldFile(s));
        LevelRules global = LevelRules.read(LevelRules.globalFile());
        LevelRules.active = own != null ? own : global != null ? global : LevelRules.defaults();
    }

    private static void save(MinecraftServer s) throws Exception {
        LevelRules.active.write(Files.exists(worldFile(s)) ? worldFile(s) : LevelRules.globalFile());
    }

    static boolean canEdit(MinecraftServer s, ServerPlayer p) {
        return s.isSingleplayerOwner(p.nameAndId()) || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    static void send(MinecraftServer s, ServerPlayer p) {
        if (ServerPlayNetworking.canSend(p, RulesPayload.TYPE)) {
            ServerPlayNetworking.send(p, new RulesPayload(LevelRules.active.toJson(), canEdit(s, p), Files.exists(worldFile(s)), s.isSingleplayer()));
        }
    }

    private static void broadcast(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) send(s, p);
    }

    /** Problems with the current settings, in plain words. */
    static List<String> warnings(MinecraftServer s) {
        List<String> out = new ArrayList<>();
        LevelRules r = LevelRules.active;
        if (!r.enabled) return out;
        s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(h -> {
            String id = h.key().identifier().toString();
            int normal = rawMax(h.value());
            int wanted = r.wantedFor(id, normal);
            int cap = r.safetyCapFor(id, normal);
            if (cap > 0 && wanted > cap) {
                out.add(name(h) + " is kept at " + cap + " (asked for " + wanted + ") because " + why(id) + " Use /maxlevel safety false to allow it.");
            } else if (cap == 0 && !r.safetyCaps && r.safetyCapLevels.containsKey(id) && wanted > r.safetyCapLevels.get(id)) {
                out.add(name(h) + " can go to " + wanted + " with safety caps off: " + why(id));
            }
        });
        return out;
    }

    private static String why(String id) {
        return switch (id) {
            case "minecraft:lure" -> "above 5 fish never bite.";
            case "minecraft:quick_charge" -> "above 5 crossbows can't load.";
            case "minecraft:multishot" -> "every level fires 2 more arrows, which lags at high levels.";
            default -> "it's on the safety list in the config.";
        };
    }

    /** Minecraft's own max level, without this mod. */
    static int rawMax(Enchantment e) {
        return e.definition().maxLevel();
    }

    static String name(Holder<Enchantment> h) {
        return h.value().description().getString();
    }

    // ---------- commands ----------

    private interface Body { void run(CommandContext<CommandSourceStack> c); }

    private int run(CommandContext<CommandSourceStack> c, Body b) {
        b.run(c);
        return Command.SINGLE_SUCCESS;
    }

    private static void reply(CommandContext<CommandSourceStack> c, Component msg) {
        c.getSource().sendSystemMessage(msg);
    }

    private static boolean admin(CommandContext<CommandSourceStack> c) {
        ServerPlayer p = c.getSource().getPlayer();
        if (p == null || canEdit(c.getSource().getServer(), p)) return true;
        reply(c, Component.literal(TAG + "Only the world owner or an operator can change this.").withStyle(ChatFormatting.RED));
        return false;
    }

    private static int edit(CommandContext<CommandSourceStack> c, Consumer<LevelRules> change, String done) {
        if (!admin(c)) return 0;
        MinecraftServer s = c.getSource().getServer();
        LevelRules r = LevelRules.fromJson(LevelRules.active.toJson());
        change.accept(r);
        LevelRules.active = r.sanitized();
        try {
            save(s);
        } catch (Exception e) {
            reply(c, Component.literal(TAG + "Changed for now, but couldn't save: " + e.getMessage()).withStyle(ChatFormatting.RED));
        }
        broadcast(s);
        reply(c, Component.literal(TAG + done).withStyle(ChatFormatting.GREEN));
        warnings(s).forEach(w -> reply(c, Component.literal("\u26a0 " + w).withStyle(ChatFormatting.GOLD)));
        return 1;
    }

    private static int enchant(CommandContext<CommandSourceStack> c, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Holder.Reference<Enchantment> h = ResourceArgument.getEnchantment(c, "enchantment");
        String id = h.key().identifier().toString();
        int normal = rawMax(h.value());
        String msg = level < 0 ? name(h) + " now follows the global max."
                : level == 0 ? name(h) + " now keeps its normal max (" + normal + ")."
                : name(h) + " can now go to " + Math.max(level, normal) + (level < normal ? " (its normal max; this mod never lowers it)" : "") + ".";
        return edit(c, r -> {
            if (level < 0) r.perEnchant.remove(id);
            else r.perEnchant.put(id, level);
        }, msg);
    }

    private static int worldFile(CommandContext<CommandSourceStack> c, boolean own) {
        if (!admin(c)) return 0;
        MinecraftServer s = c.getSource().getServer();
        try {
            if (own) {
                LevelRules.active.write(worldFile(s));
                reply(c, Component.literal(TAG + "This world now has its own copy of the settings (maxlevel.json in the world folder). Changes here won't affect other worlds.").withStyle(ChatFormatting.GREEN));
            } else {
                Files.deleteIfExists(worldFile(s));
                load(s);
                broadcast(s);
                reply(c, Component.literal(TAG + "This world uses the shared settings in config/maxlevel.json again.").withStyle(ChatFormatting.GREEN));
            }
        } catch (Exception e) {
            reply(c, Component.literal(TAG + "Couldn't do that: " + e.getMessage()).withStyle(ChatFormatting.RED));
        }
        return 1;
    }

    private void status(CommandContext<CommandSourceStack> c) {
        LevelRules r = LevelRules.active;
        MinecraftServer s = c.getSource().getServer();
        long own = r.perEnchant.values().stream().filter(v -> v > 0).count();
        long normal = r.perEnchant.values().stream().filter(v -> v == 0).count();
        reply(c, Component.literal("Max Level 2.0").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        reply(c, line("Raised levels", r.enabled ? "on" : "off"));
        reply(c, line("Max level", r.globalMax + " (" + own + " enchantments have their own, " + normal + " keep their normal max)"));
        reply(c, line("Safety caps", r.safetyCaps ? "on" : "off"));
        reply(c, line("Other mods' enchantments", r.includeModdedEnchantments ? "raised" : "normal"));
        reply(c, line("Anvil max cost", r.anvilMaxCost == 0 ? "normal" : r.anvilMaxCost + " levels (never \"Too Expensive!\")"));
        reply(c, line("Clashing / any item", (r.allowClashing ? "allowed" : "blocked") + " / " + (r.allowAnyItem ? "allowed" : "blocked")));
        reply(c, line("Settings file", fileName(s)));
        reply(c, Component.literal("/maxlevel help for commands, /maxlevel list for every enchantment, /maxlevel check for your held item.").withStyle(ChatFormatting.GRAY));
    }

    private static Component line(String k, String v) {
        return Component.literal(k + ": ").withStyle(ChatFormatting.GRAY).append(Component.literal(v).withStyle(ChatFormatting.WHITE));
    }

    private void help(CommandContext<CommandSourceStack> c) {
        String[][] rows = {
                {"/maxlevel", "show the settings"},
                {"/maxlevel list", "every enchantment and its max"},
                {"/maxlevel check", "check the item in your hand"},
                {"/maxlevel max <1-255>", "max level for all enchantments"},
                {"/maxlevel enchant <name> <level>", "own max for one enchantment"},
                {"/maxlevel enchant <name> normal", "keep its normal max"},
                {"/maxlevel enchant <name> default", "follow the global max again"},
                {"/maxlevel on | off", "turn raised levels on or off"},
                {"/maxlevel safety true|false", "keep Lure, Quick Charge, Multishot working"},
                {"/maxlevel modded true|false", "raise other mods' enchantments"},
                {"/maxlevel anvil <0-39>", "anvil max cost (0 = normal)"},
                {"/maxlevel clashing true|false", "clashing enchantments in anvils"},
                {"/maxlevel anyitem true|false", "any enchantment on any item"},
                {"/maxlevel world | global", "this world's own settings, or the shared ones"},
                {"/maxlevel reload", "reload after editing the config file"}};
        reply(c, Component.literal("Max Level commands (no cheats needed; changing settings needs the world owner or an operator)").withStyle(ChatFormatting.GOLD));
        for (String[] row : rows) {
            reply(c, Component.literal(row[0]).withStyle(ChatFormatting.AQUA).append(Component.literal(" - " + row[1]).withStyle(ChatFormatting.GRAY)));
        }
    }

    private void list(CommandContext<CommandSourceStack> c) {
        LevelRules r = LevelRules.active;
        List<Holder.Reference<Enchantment>> all = new ArrayList<>(c.getSource().getServer().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).listElements().toList());
        all.sort(java.util.Comparator.comparing(MaxLevel::name));
        MutableComponent out = Component.literal("Enchantment max levels: ").withStyle(ChatFormatting.GOLD);
        boolean first = true;
        for (Holder.Reference<Enchantment> h : all) {
            String id = h.key().identifier().toString();
            int normal = rawMax(h.value());
            int max = r.maxFor(id, normal);
            if (!first) out.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
            first = false;
            ChatFormatting col = max > normal ? ChatFormatting.GREEN : ChatFormatting.GRAY;
            out.append(Component.literal(name(h) + " " + max).withStyle(col));
        }
        reply(c, out);
    }

    private void check(CommandContext<CommandSourceStack> c) {
        ServerPlayer p = c.getSource().getPlayer();
        if (p == null) return;
        ItemStack stack = p.getMainHandItem();
        ItemEnchantments en = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        if (stack.isEmpty() || en.isEmpty()) {
            reply(c, Component.literal(TAG + "Hold an enchanted item or book first.").withStyle(ChatFormatting.YELLOW));
            return;
        }
        LevelRules r = LevelRules.active;
        reply(c, Component.literal(stack.getHoverName().getString() + ":").withStyle(ChatFormatting.GOLD));
        for (var e : en.entrySet()) {
            Holder<Enchantment> h = e.getKey();
            String id = h.unwrapKey().map(k -> k.identifier().toString()).orElse(null);
            int lv = e.getIntValue();
            int normal = rawMax(h.value());
            int max = r.maxFor(id, normal);
            int cap = r.safetyCapFor(id, normal);
            MutableComponent row = Component.literal("  " + name(h) + " " + lv).withStyle(ChatFormatting.WHITE)
                    .append(Component.literal(" (max " + max + ", normal " + normal + ")").withStyle(ChatFormatting.GRAY));
            if (lv > max) row.append(Component.literal(" above the current max: it still works, but anvils won't add more").withStyle(ChatFormatting.YELLOW));
            if (id != null && r.safetyCapLevels.containsKey(id) && lv > r.safetyCapLevels.get(id)) {
                row.append(Component.literal(" \u26a0 " + why(id)).withStyle(ChatFormatting.GOLD));
            } else if (cap > 0 && lv > cap) {
                row.append(Component.literal(" \u26a0 " + why(id)).withStyle(ChatFormatting.GOLD));
            }
            reply(c, row);
        }
    }
}
