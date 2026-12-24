package dev.effectmenu.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.effectmenu.EffectMenu;
import dev.effectmenu.StatusPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class EffectMenuClient implements ClientModInitializer {
    private static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(EffectMenu.MOD_ID, "main"));
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.effectmenu.open", InputConstants.Type.KEYSYM, 75 /* K */, category));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(EffectMenu.MOD_ID, "effect_hud"), EffectHud::render);
        ClientPlayNetworking.registerGlobalReceiver(StatusPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> AdminScreen.receive(p)));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> mc.execute(AutoRunner::onJoin));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) mc.gui.setScreen(BaseScreen.page(BaseScreen.lastPage));
            }
            AutoRunner.tick(mc);
        });
    }
}
