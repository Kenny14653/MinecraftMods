package dev.effectmenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client -> server request.
 *  effect == ""  -> clear all effects
 *  ticks  == 0   -> remove that effect
 *  ticks  == -1  -> infinite duration
 */
public record ApplyEffectPayload(String effect, int ticks, int amplifier, boolean particles)
		implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<ApplyEffectPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(EffectMenu.MOD_ID, "apply_effect"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ApplyEffectPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, ApplyEffectPayload::effect,
			ByteBufCodecs.VAR_INT, ApplyEffectPayload::ticks,
			ByteBufCodecs.VAR_INT, ApplyEffectPayload::amplifier,
			ByteBufCodecs.BOOL, ApplyEffectPayload::particles,
			ApplyEffectPayload::new);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
