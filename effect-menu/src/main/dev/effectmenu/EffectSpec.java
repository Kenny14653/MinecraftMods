package dev.effectmenu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** One effect to apply. ticks -1 = infinite. amplifier 0 = level I. */
public record EffectSpec(String id, int ticks, int amplifier, boolean particles, boolean ambient, boolean icon) {
    public static final StreamCodec<ByteBuf, EffectSpec> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, EffectSpec::id,
            ByteBufCodecs.VAR_INT, EffectSpec::ticks,
            ByteBufCodecs.VAR_INT, EffectSpec::amplifier,
            ByteBufCodecs.BOOL, EffectSpec::particles,
            ByteBufCodecs.BOOL, EffectSpec::ambient,
            ByteBufCodecs.BOOL, EffectSpec::icon,
            EffectSpec::new);
}
