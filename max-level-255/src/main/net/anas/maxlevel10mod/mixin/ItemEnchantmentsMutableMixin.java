package net.anas.maxlevel10mod.mixin;

import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** set() and upgrade() cut levels down to 255. This lets them go higher. */
@Mixin(ItemEnchantments.Mutable.class)
public class ItemEnchantmentsMutableMixin {
    @ModifyConstant(method = {"set", "upgrade"}, constant = @Constant(intValue = 255))
    private int maxlevel$limit(int old) { return Integer.MAX_VALUE; }
}
