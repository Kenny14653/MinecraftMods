package dev.effectmenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to client: the server rules (json), whether this player may edit them, and whether they may use the mod. */
public record StatusPayload(String json, boolean canEdit, boolean canUse) implements CustomPacketPayload {
    public static final Type<StatusPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(EffectMenu.MOD_ID, "status"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StatusPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, StatusPayload::json,
            ByteBufCodecs.BOOL, StatusPayload::canEdit,
            ByteBufCodecs.BOOL, StatusPayload::canUse,
            StatusPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
