package net.anas.maxlevel10mod.mixin;

import net.anas.maxlevel10mod.LevelSetting;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = {Enchantment.class})
public class EnchantmentMaxLevelMixin {
    @Inject(method = {"getMaxLevel"}, at = {@At(value = "RETURN")}, cancellable = true)
    private void forceMaxLevel(CallbackInfoReturnable<Integer> cir) {
        Enchantment self = (Enchantment) (Object) this;
        String descKey = self.description().getString().toLowerCase();
        if (descKey.contains("silk") || descKey.contains("mending") || descKey.contains("curse")
                || descKey.contains("infinity") || descKey.contains("channeling")) {
            return;
        }
        if (descKey.contains("lure")) {
            if (cir.getReturnValue() < 5) cir.setReturnValue(5);
            return;
        }
        int wanted = LevelSetting.get();
        if (descKey.contains("multishot")) wanted = Math.min(wanted, LevelSetting.MULTISHOT_CAP);
        int original = cir.getReturnValue();
        if (original < wanted) cir.setReturnValue(wanted);
    }
}
