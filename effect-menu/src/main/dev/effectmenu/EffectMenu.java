package dev.effectmenu;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Server side: checks permissions and limits, then applies or removes effects. Never trusts the client's values. */
public class EffectMenu implements ModInitializer {
    public static final String MOD_ID = "effectmenu";

    @Override
    public void onInitialize() {
        ServerConfig.load();
        PayloadTypeRegistry.serverboundPlay().register(ApplyPayload.TYPE, ApplyPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RemovePayload.TYPE, RemovePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AdminPayload.TYPE, AdminPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(StatusPayload.TYPE, StatusPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ApplyPayload.TYPE, (p, ctx) -> ctx.server().execute(() -> apply(ctx.server(), ctx.player(), p)));
        ServerPlayNetworking.registerGlobalReceiver(RemovePayload.TYPE, (p, ctx) -> ctx.server().execute(() -> remove(ctx.server(), ctx.player(), p)));
        ServerPlayNetworking.registerGlobalReceiver(AdminPayload.TYPE, (p, ctx) -> ctx.server().execute(() -> admin(ctx.server(), ctx.player(), p)));
    }

    static boolean isAdmin(MinecraftServer server, ServerPlayer p) {
        return server.isSingleplayerOwner(p.nameAndId()) || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    static boolean canUse(MinecraftServer server, ServerPlayer p) {
        if (isAdmin(server, p)) return true;
        return switch (ServerConfig.INSTANCE.whoCanUse) {
            case "everyone" -> true;
            case "operators" -> false;
            default -> p.isCreative();
        };
    }

    private static void msg(ServerPlayer p, String s, ChatFormatting c) {
        p.sendSystemMessage(Component.literal("[Effect Menu] " + s).withStyle(c));
    }

    private static void sendStatus(MinecraftServer server, ServerPlayer p) {
        ServerPlayNetworking.send(p, new StatusPayload(ServerConfig.INSTANCE.toJson(), isAdmin(server, p), canUse(server, p)));
    }

    private static void log(ServerPlayer p, String what) {
        if (ServerConfig.INSTANCE.logActions) System.out.println("[Effect Menu] " + p.getName().getString() + " " + what);
    }

    /** Checks permission and finds who the action is for. Null = refused (the player was told why). */
    private static ServerPlayer target(MinecraftServer server, ServerPlayer p, String name) {
        if (!canUse(server, p)) {
            String who = ServerConfig.INSTANCE.whoCanUse;
            msg(p, who.equals("operators") ? "Only operators can use Effect Menu on this server."
                    : "You need to be in creative mode to use Effect Menu on this server.", ChatFormatting.RED);
            sendStatus(server, p);
            return null;
        }
        if (name == null || name.isBlank() || name.equalsIgnoreCase(p.getName().getString())) return p;
        if (!isAdmin(server, p)) {
            msg(p, "Only operators can change other players' effects.", ChatFormatting.RED);
            return null;
        }
        ServerPlayer t = server.getPlayerList().getPlayerByName(name);
        if (t == null) msg(p, name + " isn't online.", ChatFormatting.RED);
        return t;
    }

    private static Holder<MobEffect> effect(String id) {
        Identifier rl = Identifier.tryParse(id);
        if (rl == null) return null;
        Optional<Holder.Reference<MobEffect>> h = BuiltInRegistries.MOB_EFFECT.get(rl);
        return h.orElse(null);
    }

    private static void apply(MinecraftServer server, ServerPlayer p, ApplyPayload payload) {
        ServerPlayer t = target(server, p, payload.target());
        if (t == null) return;
        boolean admin = isAdmin(server, p);
        ServerConfig cfg = ServerConfig.INSTANCE;
        int applied = 0;
        List<String> refused = new ArrayList<>();
        for (EffectSpec s : payload.effects()) {
            Holder<MobEffect> h = effect(s.id());
            if (h == null) continue;
            int ticks = s.ticks() < 0 ? MobEffectInstance.INFINITE_DURATION : Math.max(1, s.ticks());
            int amp = Math.max(0, Math.min(255, s.amplifier()));
            if (!admin) {
                String why = cfg.checkEffect(BuiltInRegistries.MOB_EFFECT.getKey(h.value()));
                if (why == null && !cfg.allowHarmful && h.value().getCategory() == MobEffectCategory.HARMFUL) why = "harmful effects are off";
                if (why != null) { refused.add(h.value().getDisplayName().getString()); continue; }
                if (ticks == MobEffectInstance.INFINITE_DURATION && !cfg.allowInfinite) ticks = cfg.maxSeconds > 0 ? cfg.maxSeconds * 20 : 20 * 60 * 60;
                if (cfg.maxSeconds > 0 && ticks != MobEffectInstance.INFINITE_DURATION) ticks = Math.min(ticks, cfg.maxSeconds * 20);
                amp = Math.min(amp, cfg.maxLevel - 1);
            }
            // Replace rather than merge, so lowering a level or shortening a duration works too.
            t.removeEffect(h);
            if (t.addEffect(new MobEffectInstance(h, ticks, amp, s.ambient(), s.particles(), s.icon()))) applied++;
        }
        if (!refused.isEmpty()) msg(p, "Not allowed on this server: " + String.join(", ", refused), ChatFormatting.RED);
        if (applied > 0) {
            Component done = Component.literal("[Effect Menu] Applied " + applied + (applied == 1 ? " effect" : " effects")
                    + (t != p ? " to " + t.getName().getString() : "")).withStyle(ChatFormatting.GREEN);
            p.sendSystemMessage(done, true);
            if (t != p) msg(t, p.getName().getString() + " gave you " + applied + (applied == 1 ? " effect" : " effects"), ChatFormatting.GREEN);
            log(p, "applied " + applied + " effects to " + t.getName().getString());
        }
    }

    private static void remove(MinecraftServer server, ServerPlayer p, RemovePayload payload) {
        ServerPlayer t = target(server, p, payload.target());
        if (t == null) return;
        int removed = 0;
        if (payload.mode() == RemovePayload.ALL) {
            removed = t.getActiveEffects().size();
            t.removeAllEffects();
        } else if (payload.mode() == RemovePayload.LISTED) {
            for (String id : payload.ids()) {
                Holder<MobEffect> h = effect(id);
                if (h != null && t.removeEffect(h)) removed++;
            }
        } else {
            MobEffectCategory cat = payload.mode() == RemovePayload.BENEFICIAL ? MobEffectCategory.BENEFICIAL
                    : payload.mode() == RemovePayload.HARMFUL ? MobEffectCategory.HARMFUL : MobEffectCategory.NEUTRAL;
            for (MobEffectInstance i : new ArrayList<>(t.getActiveEffects())) {
                if (i.getEffect().value().getCategory() == cat && t.removeEffect(i.getEffect())) removed++;
            }
        }
        if (removed > 0) {
            p.sendSystemMessage(Component.literal("[Effect Menu] Removed " + removed + (removed == 1 ? " effect" : " effects")
                    + (t != p ? " from " + t.getName().getString() : "")).withStyle(ChatFormatting.YELLOW), true);
            log(p, "removed " + removed + " effects from " + t.getName().getString());
        }
    }

    private static void admin(MinecraftServer server, ServerPlayer p, AdminPayload payload) {
        if (!payload.json().isEmpty()) {
            if (!isAdmin(server, p)) {
                msg(p, "Only operators can change Effect Menu's server settings.", ChatFormatting.RED);
            } else {
                try {
                    ServerConfig.INSTANCE = ServerConfig.fromJson(payload.json());
                    ServerConfig.save();
                    msg(p, "Server settings saved.", ChatFormatting.GREEN);
                    log(p, "changed server settings");
                } catch (Exception e) {
                    msg(p, "Couldn't save settings: " + e.getMessage(), ChatFormatting.RED);
                }
            }
        }
        sendStatus(server, p);
    }
}
