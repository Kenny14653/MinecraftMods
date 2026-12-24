package net.anas.maxenchantmod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A key press sent to the server. The server does all the work and checks everything. */
public record ActionPayload(int action) implements CustomPacketPayload {
    public static final int HELD = 0, GEAR = 1, INVENTORY = 2, UNDO = 3, REPEAT = 4, COPY = 5, SHIFT = 6;
    public static final Type<ActionPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("max-enchant", "action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ActionPayload::action, ActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
