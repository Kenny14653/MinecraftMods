package dev.itemgiver;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Optional;

public final class ItemGiver implements ModInitializer {
    public static final String MOD_ID = "itemgiver";
    public static Item BLOCK_PLACER;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Identifier placerId = id("block_placer");
        BLOCK_PLACER = Registry.register(BuiltInRegistries.ITEM, placerId,
                new BlockPlacerItem(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM, placerId))
                        .stacksTo(64)));

        ServerConfig.load();
        PayloadTypeRegistry.serverboundPlay().register(GivePayload.TYPE, GivePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SpawnPayload.TYPE, SpawnPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BuildPayload.TYPE, BuildPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(InvPayload.TYPE, InvPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AdminPayload.TYPE, AdminPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SettingsPayload.TYPE, SettingsPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(GivePayload.TYPE,
                (payload, ctx) -> ctx.server().execute(() -> give(ctx.server(), ctx.player(), payload)));
        ServerPlayNetworking.registerGlobalReceiver(SpawnPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> {
            if (check(ctx.server(), ctx.player(), ServerConfig.INSTANCE.allowMobSpawning, "Mob spawning")) ServerOps.spawn(ctx.player(), payload);
        }));
        ServerPlayNetworking.registerGlobalReceiver(BuildPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> {
            if (check(ctx.server(), ctx.player(), ServerConfig.INSTANCE.allowBuildTools, "Build tools")) ServerOps.build(ctx.player(), payload);
        }));
        ServerPlayNetworking.registerGlobalReceiver(InvPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> {
            if (check(ctx.server(), ctx.player(), ServerConfig.INSTANCE.allowInventoryTools, "Inventory tools")) ServerOps.inventory(ctx.player(), payload.action());
        }));
        ServerPlayNetworking.registerGlobalReceiver(AdminPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> admin(ctx.server(), ctx.player(), payload)));
    }

    /** True for blocks that have no item of their own (end portal, water, lava, fire...). */
    public static boolean isItemlessBlock(Block block) {
        return block.asItem() == Items.AIR && !block.defaultBlockState().isAir();
    }

    /** A placer stack that places the given block. */
    public static ItemStack placerFor(Block block, int count) {
        ItemStack stack = new ItemStack(BLOCK_PLACER, count);
        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(), List.of(), List.of(blockId), List.of()));
        return stack;
    }

    private static boolean isAdmin(MinecraftServer server, ServerPlayer player) {
        if (server.isSingleplayerOwner(player.nameAndId())) return true;
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    private static boolean allowed(MinecraftServer server, ServerPlayer player) {
        return isAdmin(server, player) || "everyone".equals(ServerConfig.INSTANCE.whoCanUse);
    }

    /** General permission plus a feature switch. Operators and the singleplayer owner ignore feature switches. */
    private static boolean check(MinecraftServer server, ServerPlayer player, boolean featureOn, String feature) {
        if (!allowed(server, player)) {
            ServerOps.msg(player, "You need to be an operator to use this.", ChatFormatting.RED);
            return false;
        }
        if (!featureOn && !isAdmin(server, player)) {
            ServerOps.msg(player, feature + " are turned off on this server.", ChatFormatting.RED);
            return false;
        }
        return true;
    }

    static void log(ServerPlayer player, String what) {
        if (ServerConfig.INSTANCE.logActions) System.out.println("[Item Giver] " + player.getName().getString() + " " + what);
    }

    private static void admin(MinecraftServer server, ServerPlayer player, AdminPayload payload) {
        boolean canEdit = isAdmin(server, player);
        if (!payload.json().isEmpty()) {
            if (!canEdit) {
                ServerOps.msg(player, "Only operators can change Item Giver's server settings.", ChatFormatting.RED);
            } else {
                try {
                    ServerConfig.INSTANCE = ServerConfig.fromJson(payload.json());
                    ServerConfig.save();
                    ServerOps.msg(player, "Server settings saved.", ChatFormatting.GREEN);
                    log(player, "changed server settings");
                } catch (Exception e) {
                    ServerOps.msg(player, "Couldn't save settings: " + e.getMessage(), ChatFormatting.RED);
                }
            }
        }
        ServerPlayNetworking.send(player, new SettingsPayload(ServerConfig.INSTANCE.toJson(), canEdit));
    }

    private static void give(MinecraftServer server, ServerPlayer player, GivePayload payload) {
        if (!allowed(server, player)) {
            player.sendSystemMessage(Component.literal("[Item Giver] You need to be an operator to use this.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        ItemStack stack = payload.stack();
        if (stack == null || stack.isEmpty()) return;
        String denied = isAdmin(server, player) ? null : ServerConfig.INSTANCE.checkItem(stack);
        if (denied != null) {
            ServerOps.msg(player, denied, ChatFormatting.RED);
            return;
        }
        ServerPlayer giver = player;
        if (!payload.target().isBlank() && !payload.target().equalsIgnoreCase(player.getName().getString())) {
            if (!ServerConfig.INSTANCE.allowGiveToOthers && !isAdmin(server, player)) {
                ServerOps.msg(player, "Giving to other players is turned off on this server.", ChatFormatting.RED);
                return;
            }
            ServerPlayer target = server.getPlayerList().getPlayerByName(payload.target());
            if (target == null) {
                ServerOps.msg(player, payload.target() + " isn't online.", ChatFormatting.RED);
                return;
            }
            player = target;
        }
        GiveMode mode = GiveMode.byId(payload.mode());
        int limit = isAdmin(server, giver) ? 64 * 36 : ServerConfig.INSTANCE.maxAmount;
        int count = Math.max(1, Math.min(payload.count(), limit));
        int max = Math.max(1, stack.getMaxStackSize());
        String where = "";
        switch (mode) {
            case DROP -> {
                for (int given = 0; given < count; ) {
                    int n = Math.min(max, count - given);
                    player.drop(stack.copyWithCount(n), false);
                    given += n;
                }
                where = " (dropped)";
            }
            case HAND -> {
                int first = Math.min(max, count);
                ItemStack old = player.getMainHandItem().copy();
                player.setItemInHand(InteractionHand.MAIN_HAND, stack.copyWithCount(first));
                if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);
                for (int given = first; given < count; ) {
                    int n = Math.min(max, count - given);
                    player.getInventory().placeItemBackInInventory(stack.copyWithCount(n));
                    given += n;
                }
                where = " (in hand)";
            }
            case ENDER -> {
                int overflow = 0;
                for (int given = 0; given < count; ) {
                    int n = Math.min(max, count - given);
                    ItemStack rest = player.getEnderChestInventory().addItem(stack.copyWithCount(n));
                    if (!rest.isEmpty()) {
                        overflow += rest.getCount();
                        player.getInventory().placeItemBackInInventory(rest);
                    }
                    given += n;
                }
                where = overflow > 0 ? " (ender chest full, " + overflow + " went to your inventory)" : " (ender chest)";
            }
            default -> {
                for (int given = 0; given < count; ) {
                    int n = Math.min(max, count - given);
                    player.getInventory().placeItemBackInInventory(stack.copyWithCount(n));
                    given += n;
                }
            }
        }
        player.sendSystemMessage(Component.literal("[Item Giver] " + (giver == player ? "Gave " : giver.getName().getString() + " gave you ") + count + " x ")
                .append(stack.getHoverName()).append(where).withStyle(ChatFormatting.GREEN), true);
        if (giver != player) {
            giver.sendSystemMessage(Component.literal("[Item Giver] Gave " + player.getName().getString() + " " + count + " x ")
                    .append(stack.getHoverName()).withStyle(ChatFormatting.GREEN), true);
        }
        log(giver, "gave " + count + " x " + BuiltInRegistries.ITEM.getKey(stack.getItem()) + " to " + player.getName().getString());
    }
}
