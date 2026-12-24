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
import net.minecraft.client.Minecraft;

public class MaxEnchantClient implements ClientModInitializer {
    /** J: max enchant the held item right away, like 1.0. Shift+J opens the menu. */
    private static KeyMapping enchantKey;
    /** Optional separate key for the menu (no default). */
    private static KeyMapping menuKey;

    @Override
    public void onInitializeClient() {
        enchantKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.maxenchant.apply", InputConstants.Type.KEYSYM, 74 /* J */, KeyMapping.Category.MISC));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.maxenchant.menu", InputConstants.Type.KEYSYM, -1, KeyMapping.Category.MISC));
        ClientPlayNetworking.registerGlobalReceiver(RulesPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            Rules.receive(p);
            RulesScreen.received();
        }));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (enchantKey.consumeClick()) {
                if (mc.player == null || mc.gui.screen() != null) continue;
                if (mc.hasShiftDown()) openMenu(mc);
                else quickMax(mc);
            }
            while (menuKey.consumeClick()) openMenu(mc);
        });
    }

    private static void openMenu(Minecraft mc) {
        if (mc.player != null && mc.gui.screen() == null) mc.gui.setScreen(Base.page(Base.lastPage));
    }

    private static void quickMax(Minecraft mc) {
        if (mc.player.getMainHandItem().isEmpty()) return;
        if (ClientPlayNetworking.canSend(QuickPayload.TYPE)) {
            ClientPlayNetworking.send(new QuickPayload(QuickPayload.MAX, Slots.MAIN_HAND, Store.get().silk));
        } else if (ClientPlayNetworking.canSend(EnchantRequestPayload.TYPE)) {
            ClientPlayNetworking.send(new EnchantRequestPayload()); // a 1.0 server
        }
    }
}
