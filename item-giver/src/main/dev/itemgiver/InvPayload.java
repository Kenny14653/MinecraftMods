package dev.itemgiver;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Inventory tools. See ServerOps for the actions. */
public record InvPayload(int action) implements CustomPacketPayload {
    public static final Type<InvPayload> TYPE = new Type<>(ItemGiver.id("inventory"));
    public static final StreamCodec<RegistryFriendlyByteBuf, InvPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, InvPayload::action, InvPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
