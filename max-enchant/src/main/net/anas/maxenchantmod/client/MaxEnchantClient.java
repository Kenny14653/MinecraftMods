/*
 * Decompiled with CFR 0.152.
 */
package net.anas.maxenchantmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.anas.maxenchantmod.network.EnchantRequestPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class MaxEnchantClient
implements ClientModInitializer {
    private static KeyMapping enchantKey;

    public void onInitializeClient() {
        enchantKey = KeyMappingHelper.registerKeyMapping((KeyMapping)new KeyMapping("key.maxenchant.apply", InputConstants.Type.KEYSYM, 74, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (enchantKey.consumeClick()) {
                if (client.player == null || client.player.getMainHandItem().isEmpty()) continue;
                ClientPlayNetworking.send((CustomPacketPayload)new EnchantRequestPayload());
            }
        });
    }
}

