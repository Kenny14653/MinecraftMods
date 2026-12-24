package net.anas.maxlevel.mixin;

import net.anas.maxlevel.LevelRules;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public class EnchantmentMixin {
    @Inject(method = "getMaxLevel", at = @At("RETURN"), cancellable = true)
    private void maxlevel$max(CallbackInfoReturnable<Integer> cir) {
        String id = LevelRules.idOf((Enchantment) (Object) this);
        int original = cir.getReturnValue();
        int r = LevelRules.active.maxFor(id, original);
        if (r != original) cir.setReturnValue(r);
    }

    @Inject(method = "canEnchant", at = @At("RETURN"), cancellable = true)
    private void maxlevel$anyItem(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        LevelRules r = LevelRules.active;
        if (!cir.getReturnValue() && r.enabled && r.allowAnyItem && !stack.isEmpty()) cir.setReturnValue(true);
    }

    @Inject(method = "areCompatible", at = @At("HEAD"), cancellable = true)
    private static void maxlevel$compatible(Holder<Enchantment> a, Holder<Enchantment> b, CallbackInfoReturnable<Boolean> cir) {
        LevelRules r = LevelRules.active;
        if (r.enabled && r.allowClashing) cir.setReturnValue(!a.equals(b));
    }
}
