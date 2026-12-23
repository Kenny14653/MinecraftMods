package dev.effectmenu;

import java.util.Optional;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public class EffectMenu implements ModInitializer {
	public static final String MOD_ID = "effectmenu";

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(ApplyEffectPayload.TYPE, ApplyEffectPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ApplyEffectPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			MinecraftServer server = context.server();

			// Singleplayer, or creative mode on a server. Change this check if you want stricter rules.
			if (!(server.isSingleplayer() || player.isCreative())) {
				player.sendSystemMessage(Component.literal("Effect Menu: creative mode required on servers."));
				return;
			}

			if (payload.effect().isEmpty()) {
				player.removeAllEffects();
				return;
			}

			Identifier id = Identifier.tryParse(payload.effect());
			if (id == null) {
				return;
			}
			Optional<Holder.Reference<MobEffect>> effect = BuiltInRegistries.MOB_EFFECT.get(id);
			if (effect.isEmpty()) {
				return;
			}

			if (payload.ticks() == 0) {
				player.removeEffect(effect.get());
				return;
			}

			int ticks = Math.max(payload.ticks(), -1); // -1 = infinite
			int amplifier = Math.min(Math.max(payload.amplifier(), 0), 255);
			player.addEffect(new MobEffectInstance(effect.get(), ticks, amplifier, false, payload.particles(), true));
		});
	}
}
