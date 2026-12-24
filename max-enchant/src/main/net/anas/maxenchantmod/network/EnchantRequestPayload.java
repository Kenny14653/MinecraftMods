/*
 * Decompiled with CFR 0.152.
 */
package net.anas.maxenchantmod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record EnchantRequestPayload() implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<EnchantRequestPayload> TYPE = new CustomPacketPayload.Type(Identifier.fromNamespaceAndPath((String)"max-enchant", (String)"enchant_request"));
    public static final StreamCodec<FriendlyByteBuf, EnchantRequestPayload> CODEC = StreamCodec.unit(new EnchantRequestPayload());

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

