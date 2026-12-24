package net.anas.maxenchantmod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Quick actions worked out on the server. action: 0 max everything, 1 clear, 2 auto max on, 3 auto max off. silk: 0 random, 1 Silk Touch, 2 Fortune. */
public record QuickPayload(int action, int slot, int silk) implements CustomPacketPayload {
    public static final int MAX = 0, CLEAR = 1, AUTO_ON = 2, AUTO_OFF = 3;
    public static final Type<QuickPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("max-enchant", "quick"));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuickPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, QuickPayload::action, ByteBufCodecs.VAR_INT, QuickPayload::slot, ByteBufCodecs.VAR_INT, QuickPayload::silk,
            QuickPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
