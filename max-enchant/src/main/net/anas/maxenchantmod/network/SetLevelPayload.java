package net.anas.maxenchantmod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Shift+J: the level J should use. */
public record SetLevelPayload(int level) implements CustomPacketPayload {
    public static final Type<SetLevelPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("max-enchant", "set_level"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SetLevelPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetLevelPayload::level, SetLevelPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
