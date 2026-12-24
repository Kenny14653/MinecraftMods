package net.anas.maxlevel;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;

public class MaxLevel implements ModInitializer {
    private static MinecraftServer server;

    @Override
    public void onInitialize() {
        LevelRules g = LevelRules.read(LevelRules.globalFile());
        if (g == null) {
            g = LevelRules.defaults();
            g.write(LevelRules.globalFile());
        }
        LevelRules.active = g;

        PayloadTypeRegistry.clientboundPlay().register(RulesPayload.TYPE, RulesPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EditPayload.TYPE, EditPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            LevelRules.index(s.registryAccess());
            LevelRules own = LevelRules.read(worldFile(s));
            LevelRules global = LevelRules.read(LevelRules.globalFile());
            LevelRules.active = own != null ? own : global != null ? global : LevelRules.defaults();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> send(s, handler.player));
        ServerPlayNetworking.registerGlobalReceiver(EditPayload.TYPE, (p, ctx) -> ctx.server().execute(() -> edit(ctx.server(), ctx.player(), p)));
    }

    static Path worldFile(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("maxlevel.json"); }

    static boolean canEdit(MinecraftServer s, ServerPlayer p) {
        return s.isSingleplayerOwner(p.nameAndId()) || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    static void send(MinecraftServer s, ServerPlayer p) {
        ServerPlayNetworking.send(p, new RulesPayload(LevelRules.active.toJson(), canEdit(s, p), Files.exists(worldFile(s)), s.isSingleplayer()));
    }

    private static void edit(MinecraftServer s, ServerPlayer p, EditPayload payload) {
        if (!payload.json().isEmpty()) {
            if (!canEdit(s, p)) {
                p.sendSystemMessage(Component.literal("[Max Level] Only operators can change the level rules.").withStyle(ChatFormatting.RED));
            } else {
                LevelRules r = LevelRules.fromJson(payload.json());
                try {
                    if (payload.worldOnly()) {
                        r.write(worldFile(s));
                    } else {
                        Files.deleteIfExists(worldFile(s));
                        r.write(LevelRules.globalFile());
                    }
                } catch (Exception e) {
                    p.sendSystemMessage(Component.literal("[Max Level] Couldn't save: " + e.getMessage()).withStyle(ChatFormatting.RED));
                    return;
                }
                LevelRules.active = r;
                p.sendSystemMessage(Component.literal("[Max Level] Saved " + (payload.worldOnly() ? "for this world" : "for all worlds")
                        + ". Changes apply right away.").withStyle(ChatFormatting.GREEN));
                System.out.println("[Max Level] " + p.getName().getString() + " changed the level rules");
                for (ServerPlayer other : s.getPlayerList().getPlayers()) send(s, other);
                return;
            }
        }
        send(s, p);
    }
}
