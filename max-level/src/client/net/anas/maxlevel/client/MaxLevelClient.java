package net.anas.maxlevel.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.anas.maxlevel.LevelRules;
import net.anas.maxlevel.RulesPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class MaxLevelClient implements ClientModInitializer {
    private static KeyMapping key;
    static RulesPayload last;

    @Override
    public void onInitializeClient() {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.maxlevel.open", InputConstants.Type.KEYSYM, 85 /* U */, KeyMapping.Category.MISC));
        ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> mc.execute(() -> {
            if (mc.level != null) LevelRules.index(mc.level.registryAccess());
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            last = null;
            if (!mc.hasSingleplayerServer()) {
                LevelRules g = LevelRules.read(LevelRules.globalFile());
                LevelRules.active = g != null ? g : LevelRules.defaults();
            }
        }));
        ClientPlayNetworking.registerGlobalReceiver(RulesPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            last = p;
            // In singleplayer the built-in server already shares these rules. On a server, use the server's.
            if (!ctx.client().hasSingleplayerServer()) LevelRules.active = LevelRules.fromJson(p.json());
            if (ctx.client().gui.screen() instanceof MaxLevelScreen s) s.received();
        }));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) mc.gui.setScreen(new MaxLevelScreen());
            }
        });
    }

    static boolean installedOnServer() {
        return ClientPlayNetworking.canSend(net.anas.maxlevel.EditPayload.TYPE);
    }

    static Minecraft mc() { return Minecraft.getInstance(); }
}
