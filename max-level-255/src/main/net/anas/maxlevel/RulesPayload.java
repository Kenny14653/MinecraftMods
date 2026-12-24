package net.anas.maxlevel;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to client: the rules in effect, whether you may edit them, and whether this world has its own. */
public record RulesPayload(String json, boolean canEdit, boolean worldOwn, boolean singleplayer) implements CustomPacketPayload {
    public static final Type<RulesPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("max-level", "rules"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RulesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, RulesPayload::json,
            ByteBufCodecs.BOOL, RulesPayload::canEdit,
            ByteBufCodecs.BOOL, RulesPayload::worldOwn,
            ByteBufCodecs.BOOL, RulesPayload::singleplayer,
            RulesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
