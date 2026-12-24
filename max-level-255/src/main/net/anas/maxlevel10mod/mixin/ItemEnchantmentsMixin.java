package net.anas.maxlevel10mod.mixin;

import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Minecraft refuses to save or build enchantments above level 255. This lifts that limit. */
@Mixin(ItemEnchantments.class)
public class ItemEnchantmentsMixin {
    /** The save format (Codec.intRange(1, 255)). */
    @ModifyConstant(method = "<clinit>", constant = @Constant(intValue = 255))
    private static int maxlevel$codecLimit(int old) { return Integer.MAX_VALUE; }

    /** The check that throws "Enchantment ... level out of range". */
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 255))
    private int maxlevel$checkLimit(int old) { return Integer.MAX_VALUE; }
}
