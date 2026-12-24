package dev.effectmenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Apply several effects at once. target "" = yourself, otherwise a player name (operators only). */
public record ApplyPayload(String target, List<EffectSpec> effects) implements CustomPacketPayload {
    public static final Type<ApplyPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(EffectMenu.MOD_ID, "apply_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ApplyPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ApplyPayload::target,
            EffectSpec.STREAM_CODEC.apply(ByteBufCodecs.list(256)), ApplyPayload::effects,
            ApplyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
