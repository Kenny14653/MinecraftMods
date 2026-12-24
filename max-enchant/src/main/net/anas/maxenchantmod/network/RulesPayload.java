package net.anas.maxenchantmod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to client: the rules, whether you may edit them, whether you may use the mod, and your auto max setting. */
public record RulesPayload(String json, boolean canEdit, boolean canUse, boolean autoMax) implements CustomPacketPayload {
    public static final Type<RulesPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("max-enchant", "rules"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RulesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, RulesPayload::json, ByteBufCodecs.BOOL, RulesPayload::canEdit,
            ByteBufCodecs.BOOL, RulesPayload::canUse, ByteBufCodecs.BOOL, RulesPayload::autoMax, RulesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
