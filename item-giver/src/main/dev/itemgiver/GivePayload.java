package dev.itemgiver;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Client asks for an exact item stack, a count, where to put it, and who gets it (empty = yourself). */
public record GivePayload(ItemStack stack, int count, int mode, String target) implements CustomPacketPayload {
    public static final Type<GivePayload> TYPE = new Type<>(ItemGiver.id("give_v3"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GivePayload> CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, GivePayload::stack,
            ByteBufCodecs.VAR_INT, GivePayload::count,
            ByteBufCodecs.VAR_INT, GivePayload::mode,
            ByteBufCodecs.STRING_UTF8, GivePayload::target,
            GivePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
