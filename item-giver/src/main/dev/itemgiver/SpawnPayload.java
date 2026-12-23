package dev.itemgiver;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Spawn entities. flags: 1 baby, 2 no AI, 4 glowing, 8 equip held item, 16 equip armor, 32 silent, 64 invulnerable. where: 0 me, 1 looking at. */
public record SpawnPayload(String entity, int count, int flags, String name, int where) implements CustomPacketPayload {
    public static final int BABY = 1, NO_AI = 2, GLOWING = 4, HELD = 8, ARMOR = 16, SILENT = 32, INVULNERABLE = 64;
    public static final Type<SpawnPayload> TYPE = new Type<>(ItemGiver.id("spawn"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpawnPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SpawnPayload::entity,
            ByteBufCodecs.VAR_INT, SpawnPayload::count,
            ByteBufCodecs.VAR_INT, SpawnPayload::flags,
            ByteBufCodecs.STRING_UTF8, SpawnPayload::name,
            ByteBufCodecs.VAR_INT, SpawnPayload::where,
            SpawnPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
