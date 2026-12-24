/*
 * Decompiled with CFR 0.152.
 */
package net.anas.maxenchantmod;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Random;
import net.anas.maxenchantmod.EnchantWhitelistConfig;
import net.anas.maxenchantmod.network.EnchantRequestPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class MaxEnchant
implements ModInitializer {
    public static final Random RANDOM = new Random();

    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(EnchantRequestPayload.TYPE, EnchantRequestPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EnchantRequestPayload.TYPE, (payload, context) -> context.server().execute(() -> {
            ServerPlayer player = context.player();
            ItemStack stack = player.getMainHandItem();
            if (!stack.isEmpty()) {
                MaxEnchant.applyMaxEnchants(stack, player.level().registryAccess());
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7a\u2726 Applied all max enchantments!"));
            }
        }));
        EnchantWhitelistConfig.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, environment) -> dispatcher.register((LiteralArgumentBuilder)Commands.literal((String)"maxenchant").executes(context -> {
            Entity patt0$temp = ((CommandSourceStack)context.getSource()).getEntity();
            if (!(patt0$temp instanceof ServerPlayer)) {
                return 0;
            }
            ServerPlayer player = (ServerPlayer)patt0$temp;
            ItemStack stack = player.getMainHandItem();
            if (stack.isEmpty()) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Hold an item in your main hand first."));
                return 0;
            }
            RegistryAccess registryAccess = player.level().registryAccess();
            MaxEnchant.applyMaxEnchants(stack, registryAccess);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"\u00a7a\u2726 Applied all max enchantments!"), false);
            return 1;
        })));
    }

    public static void applyMaxEnchants(ItemStack stack, RegistryAccess registryAccess) {
        Registry<Enchantment> enchantmentRegistry = registryAccess.lookupOrThrow(Registries.ENCHANTMENT);
        boolean useSilkTouch = RANDOM.nextBoolean();
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting((ItemStack)stack));
        for (Holder.Reference<Enchantment> entry : enchantmentRegistry.listElements().toList()) {
            Object enchantId;
            Enchantment enchantment = entry.value();
            String loc = entry.key().toString();
            Object object = enchantId = loc.contains("/") ? loc.substring(loc.lastIndexOf(47) + 1).trim().replace("]", "") : loc.replace("ResourceKey[minecraft:enchantment / ", "").replace("]", "").trim();
            if (!((String)enchantId).contains(":")) {
                enchantId = "minecraft:" + (String)enchantId;
            }
            System.out.println("[MaxEnchant] id=" + (String)enchantId + " canEnchant=" + enchantment.canEnchant(stack) + " allowed=" + EnchantWhitelistConfig.isAllowed((String)enchantId));
            if (!enchantment.canEnchant(stack) || !EnchantWhitelistConfig.isAllowed((String)enchantId) || loc.contains("silk_touch") && !useSilkTouch || loc.contains("fortune") && useSilkTouch) continue;
            mutable.set(entry, enchantment.getMaxLevel());
        }
        EnchantmentHelper.setEnchantments((ItemStack)stack, (ItemEnchantments)mutable.toImmutable());
    }
}

