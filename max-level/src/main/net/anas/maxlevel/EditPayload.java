package net.anas.maxlevel;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client to server: empty json = "send me the rules"; otherwise save them, for this world only or for all worlds. */
public record EditPayload(String json, boolean worldOnly) implements CustomPacketPayload {
    public static final Type<EditPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("max-level", "edit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EditPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, EditPayload::json,
            ByteBufCodecs.BOOL, EditPayload::worldOnly,
            EditPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
