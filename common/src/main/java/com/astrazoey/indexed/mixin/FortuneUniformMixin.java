package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.FortuneBalance;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Glowstone, melons, etc. (uniform_bonus_count): vanilla formula with the Fortune level scaled by 3/5. limit_count still applies afterwards. */
@Mixin(targets = "net.minecraft.world.level.storage.loot.functions.ApplyBonusCount$UniformBonusCount")
public class FortuneUniformMixin {
    @Shadow @Final private int bonusMultiplier;

    @Inject(method = "calculateNewCount", at = @At("HEAD"), cancellable = true)
    private void indexed$scaleFortune(RandomSource random, int count, int level, CallbackInfoReturnable<Integer> cir) {
        if (FortuneBalance.isFortuneBonus()) {
            cir.setReturnValue(count + random.nextInt(this.bonusMultiplier * FortuneBalance.scaledLevel(random, level) + 1));
        }
    }
}
