package net.anas.maxenchantmod.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Set the enchantments on one or more items. Level 0 removes an enchantment. replace = start from no enchantments. */
public record EnchantPayload(List<Target> targets) implements CustomPacketPayload {
    public record Target(int slot, boolean replace, List<String> ids, List<Integer> levels) {
        public static final StreamCodec<ByteBuf, Target> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Target::slot,
                ByteBufCodecs.BOOL, Target::replace,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(512)), Target::ids,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(512)), Target::levels,
                Target::new);
    }

    public static final Type<EnchantPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("max-enchant", "enchant_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EnchantPayload> CODEC = StreamCodec.composite(
            Target.CODEC.apply(ByteBufCodecs.list(64)), EnchantPayload::targets, EnchantPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
