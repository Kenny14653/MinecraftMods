package net.anas.maxlevel.mixin;

import net.anas.maxlevel.LevelRules;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Lowers anvil costs above anvilMaxCost so high-level books never hit "Too Expensive!". Optional: if it can't apply, anvils stay normal. */
@Mixin(AnvilMenu.class)
public class AnvilMenuMixin {
    @ModifyArg(method = "createResult", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V"))
    private int maxlevel$cost(int cost) {
        LevelRules r = LevelRules.active;
        if (!r.enabled || r.anvilMaxCost <= 0) return cost;
        return Math.min(cost, r.anvilMaxCost);
    }
}
