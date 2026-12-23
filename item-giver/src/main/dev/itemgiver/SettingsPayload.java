package dev.itemgiver;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: current server settings, and whether this player may change them. */
public record SettingsPayload(String json, boolean canEdit) implements CustomPacketPayload {
    public static final Type<SettingsPayload> TYPE = new Type<>(ItemGiver.id("settings"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SettingsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SettingsPayload::json,
            ByteBufCodecs.BOOL, SettingsPayload::canEdit,
            SettingsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
