package net.anas.maxenchantmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.anas.maxenchantmod.network.EnchantRequestPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class MaxEnchantClient implements ClientModInitializer {
    private static KeyMapping enchantKey;
    /** Last level typed with Shift+J (in singleplayer it starts from the saved setting). */
    static int level = 255;

    public void onInitializeClient() {
        enchantKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.maxenchant.apply", InputConstants.Type.KEYSYM, 74, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (enchantKey.consumeClick()) {
                if (client.player == null) continue;
                if (client.hasShiftDown()) {
                    String saved = System.getProperty("maxlevel.level");
                    if (saved != null) try { level = Integer.parseInt(saved); } catch (NumberFormatException ignored) {}
                    client.gui.setScreen(new LevelScreen());
                    continue;
                }
                if (client.player.getMainHandItem().isEmpty()) continue;
                ClientPlayNetworking.send((CustomPacketPayload) new EnchantRequestPayload());
            }
        });
    }
}
