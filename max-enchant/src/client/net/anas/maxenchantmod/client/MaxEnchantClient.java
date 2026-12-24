package net.anas.maxenchantmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.anas.maxenchantmod.Slots;
import net.anas.maxenchantmod.network.EnchantRequestPayload;
import net.anas.maxenchantmod.network.QuickPayload;
import net.anas.maxenchantmod.network.RulesPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

public class MaxEnchantClient implements ClientModInitializer {
    private static KeyMapping menuKey, quickKey;

    @Override
    public void onInitializeClient() {
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.maxenchant.apply", InputConstants.Type.KEYSYM, 74 /* J */, KeyMapping.Category.MISC));
        quickKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.maxenchant.quick", InputConstants.Type.KEYSYM, -1, KeyMapping.Category.MISC));
        ClientPlayNetworking.registerGlobalReceiver(RulesPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            Rules.receive(p);
            RulesScreen.received();
        }));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) mc.gui.setScreen(Base.page(Base.lastPage));
            }
            while (quickKey.consumeClick()) {
                if (mc.player == null || mc.player.getMainHandItem().isEmpty()) continue;
                if (ClientPlayNetworking.canSend(QuickPayload.TYPE)) {
                    ClientPlayNetworking.send(new QuickPayload(QuickPayload.MAX, Slots.MAIN_HAND, Store.get().silk));
                } else if (ClientPlayNetworking.canSend(EnchantRequestPayload.TYPE)) {
                    ClientPlayNetworking.send(new EnchantRequestPayload());
                }
            }
        });
    }
}
