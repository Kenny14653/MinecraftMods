package dev.itemgiver.client;

import dev.itemgiver.GivePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Sends give requests to the server and records them in Recent. */
public final class Giver {
    private Giver() {}

    public static boolean give(ItemStack stack, int count) {
        return give(stack, count, true);
    }

    public static boolean give(ItemStack stack, int count, boolean record) {
        Minecraft mc = Minecraft.getInstance();
        if (stack == null || stack.isEmpty()) return false;
        if (!ClientPlayNetworking.canSend(GivePayload.TYPE)) {
            if (mc.player != null) {
                mc.player.sendSystemMessage(Component.literal(
                        "[Item Giver] This server doesn't have Item Giver 2.1 installed.").withStyle(ChatFormatting.RED));
            }
            return false;
        }
        ClientPlayNetworking.send(new GivePayload(stack.copyWithCount(1), Math.max(1, count), ClientConfig.giveMode,
                ClientConfig.recipient == null ? "" : ClientConfig.recipient));
        if (record) {
            ClientConfig.addRecent(stack);
            ClientConfig.save();
        }
        if (ClientConfig.playSound) {
            try {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ITEM_PICKUP, 1.0F));
            } catch (Throwable ignored) {
            }
        }
        return true;
    }
}
