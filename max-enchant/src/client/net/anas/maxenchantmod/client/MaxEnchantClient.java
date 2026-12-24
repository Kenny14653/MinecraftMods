package net.anas.maxenchantmod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.anas.maxenchantmod.network.ActionPayload;
import net.anas.maxenchantmod.network.EnchantRequestPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Keys only, no menu. J works like 1.0; the other keys have no default so they don't clash with other mods. */
public class MaxEnchantClient implements ClientModInitializer {
    private static KeyMapping apply, inventory, undo, repeat, copy;

    @Override
    public void onInitializeClient() {
        apply = key("key.maxenchant.apply", 74 /* J */);
        inventory = key("key.maxenchant.inventory", -1);
        undo = key("key.maxenchant.undo", -1);
        repeat = key("key.maxenchant.repeat", -1);
        copy = key("key.maxenchant.copy", -1);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (apply.consumeClick()) send(mc, mc.hasShiftDown() ? ActionPayload.SHIFT : ActionPayload.HELD);
            while (inventory.consumeClick()) send(mc, ActionPayload.INVENTORY);
            while (undo.consumeClick()) send(mc, ActionPayload.UNDO);
            while (repeat.consumeClick()) send(mc, ActionPayload.REPEAT);
            while (copy.consumeClick()) send(mc, ActionPayload.COPY);
        });
    }

    private static KeyMapping key(String name, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYSYM, code, KeyMapping.Category.MISC));
    }

    private static void send(Minecraft mc, int action) {
        if (mc.player == null || mc.gui.screen() != null) return;
        if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
            ClientPlayNetworking.send(new ActionPayload(action));
        } else if (action == ActionPayload.HELD && ClientPlayNetworking.canSend(EnchantRequestPayload.TYPE)) {
            ClientPlayNetworking.send(new EnchantRequestPayload());
        } else {
            mc.player.sendSystemMessage(Component.literal("[Max Enchant] This server doesn't have Max Enchant 2.0.").withStyle(ChatFormatting.RED));
        }
    }
}
