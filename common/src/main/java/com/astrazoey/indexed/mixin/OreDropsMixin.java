package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.FortuneBalance;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fortune ore drops: average 1 + 0.25 x level (see FortuneBalance). Vanilla formula when nerfs are off. */
@Mixin(targets = "net.minecraft.world.level.storage.loot.functions.ApplyBonusCount$OreDrops")
public class OreDropsMixin {
    @Inject(method = "calculateNewCount", at = @At("HEAD"), cancellable = true)
    private void indexed$rebalanceOreDrops(RandomSource random, int initialCount, int enchantmentLevel, CallbackInfoReturnable<Integer> cir) {
        if (FortuneBalance.isFortuneBonus()) {
            cir.setReturnValue(FortuneBalance.oreDrops(random, initialCount, enchantmentLevel));
        }
    }
}
