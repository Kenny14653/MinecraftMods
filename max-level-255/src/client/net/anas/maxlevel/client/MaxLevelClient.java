package net.anas.maxlevel.client;

import net.anas.maxlevel.LevelRules;
import net.anas.maxlevel.RulesPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** No menu or keys: the client only follows the server's rules so tooltips and anvils match. */
public class MaxLevelClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> mc.execute(() -> {
            if (mc.level != null) LevelRules.index(mc.level.registryAccess());
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            if (!mc.hasSingleplayerServer()) {
                LevelRules g = LevelRules.read(LevelRules.globalFile());
                LevelRules.active = g != null ? g : LevelRules.defaults();
            }
        }));
        ClientPlayNetworking.registerGlobalReceiver(RulesPayload.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            // In singleplayer the built-in server already shares these rules. On a server, use the server's.
            if (!ctx.client().hasSingleplayerServer()) LevelRules.active = LevelRules.fromJson(p.json());
        }));
    }
}
