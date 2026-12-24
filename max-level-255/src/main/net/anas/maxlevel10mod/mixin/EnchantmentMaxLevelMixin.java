/*
 * Decompiled with CFR 0.152.
 */
package net.anas.maxlevel10mod.mixin;

import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={Enchantment.class})
public class EnchantmentMaxLevelMixin {
    private static final int FORCED_MAX_LEVEL = 255;

    @Inject(method={"getMaxLevel"}, at={@At(value="RETURN")}, cancellable=true)
    private void forceMaxLevel(CallbackInfoReturnable<Integer> cir) {
        Enchantment self = (Enchantment)(Object)this;
        String descKey = self.description().getString();
        if (descKey.toLowerCase().contains("silk")) {
            return;
        }
        if (descKey.toLowerCase().contains("mending")) {
            return;
        }
        if (descKey.toLowerCase().contains("curse")) {
            return;
        }
        if (descKey.toLowerCase().contains("infinity")) {
            return;
        }
        if (descKey.toLowerCase().contains("channeling")) {
            return;
        }
        if (descKey.toLowerCase().contains("lure")) {
            if ((Integer)cir.getReturnValue() < 5) {
                cir.setReturnValue(5);
            }
            return;
        }
        int original = (Integer)cir.getReturnValue();
        if (original < 255) {
            cir.setReturnValue(255);
        }
    }
}

