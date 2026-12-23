package dev.itemgiver;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Run a build tool. shape -1 = undo. size = radius for spheres/cylinders, height for cylinders. */
public record BuildPayload(int shape, BlockPos a, BlockPos b, int radius, int height, String block, String replace)
        implements CustomPacketPayload {
    public static final Type<BuildPayload> TYPE = new Type<>(ItemGiver.id("build"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BuildPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BuildPayload::shape,
            BlockPos.STREAM_CODEC, BuildPayload::a,
            BlockPos.STREAM_CODEC, BuildPayload::b,
            ByteBufCodecs.VAR_INT, BuildPayload::radius,
            ByteBufCodecs.VAR_INT, BuildPayload::height,
            ByteBufCodecs.STRING_UTF8, BuildPayload::block,
            ByteBufCodecs.STRING_UTF8, BuildPayload::replace,
            BuildPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
