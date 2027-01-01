package dev.itemgiver.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.itemgiver.SettingsPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class ItemGiverClient implements ClientModInitializer {
    private static KeyMapping openKey, pos1Key, pos2Key;

    @Override
    public void onInitializeClient() {
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.itemgiver.open", InputConstants.Type.KEYSYM, 71 /* G */, KeyMapping.Category.MISC));
        pos1Key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.itemgiver.pos1", InputConstants.Type.KEYSYM, 91 /* [ */, KeyMapping.Category.MISC));
        pos2Key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.itemgiver.pos2", InputConstants.Type.KEYSYM, 93 /* ] */, KeyMapping.Category.MISC));

        ChestSort.register();

        ClientPlayNetworking.registerGlobalReceiver(SettingsPayload.TYPE,
                (payload, ctx) -> ctx.client().execute(() -> AdminScreen.receive(payload.json(), payload.canEdit())));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) {
                if (mc.player != null && mc.gui.screen() == null) {
                    mc.gui.setScreen(new ItemGiverScreen());
                }
            }
            while (pos1Key.consumeClick()) setPos(mc, true);
            while (pos2Key.consumeClick()) setPos(mc, false);
        });
    }

    private static void setPos(Minecraft mc, boolean first) {
        if (mc.player == null || mc.gui.screen() != null) return;
        BlockPos p = BuildScreen.lookedAt();
        if (p == null) {
            mc.player.sendOverlayMessage(Component.literal("[Item Giver] Look at a block to set a build position").withStyle(ChatFormatting.YELLOW));
            return;
        }
        if (first) ClientConfig.pos1 = p; else ClientConfig.pos2 = p;
        mc.player.sendOverlayMessage(Component.literal("[Item Giver] " + (first ? "Pos 1" : "Pos 2") + " set to "
                + p.getX() + ", " + p.getY() + ", " + p.getZ()).withStyle(ChatFormatting.GREEN));
    }
}
