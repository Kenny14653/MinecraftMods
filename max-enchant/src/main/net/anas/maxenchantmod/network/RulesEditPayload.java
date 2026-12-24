package net.anas.maxenchantmod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client to server: empty json = "send me the rules", otherwise save them (operators only). */
public record RulesEditPayload(String json) implements CustomPacketPayload {
    public static final Type<RulesEditPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("max-enchant", "rules_edit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RulesEditPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, RulesEditPayload::json, RulesEditPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
