package dev.effectmenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client to server: empty json = "send me the settings", otherwise "save these settings". */
public record AdminPayload(String json) implements CustomPacketPayload {
    public static final Type<AdminPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(EffectMenu.MOD_ID, "admin"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AdminPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, AdminPayload::json, AdminPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
