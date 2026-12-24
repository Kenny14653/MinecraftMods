package dev.effectmenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Remove effects. mode: 0 the listed ids, 1 all, 2 beneficial, 3 harmful, 4 neutral. */
public record RemovePayload(String target, int mode, List<String> ids) implements CustomPacketPayload {
    public static final int LISTED = 0, ALL = 1, BENEFICIAL = 2, HARMFUL = 3, NEUTRAL = 4;
    public static final Type<RemovePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(EffectMenu.MOD_ID, "remove_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RemovePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, RemovePayload::target,
            ByteBufCodecs.VAR_INT, RemovePayload::mode,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(256)), RemovePayload::ids,
            RemovePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
