package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.FortuneBalance;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Crops (binomial_with_bonus_count): vanilla formula with the Fortune level scaled by 3/5. */
@Mixin(targets = "net.minecraft.world.level.storage.loot.functions.ApplyBonusCount$BinomialWithBonusCount")
public class FortuneBinomialMixin {
    @Shadow @Final private int extraRounds;
    @Shadow @Final private float probability;

    @Inject(method = "calculateNewCount", at = @At("HEAD"), cancellable = true)
    private void indexed$scaleFortune(RandomSource random, int count, int level, CallbackInfoReturnable<Integer> cir) {
        if (FortuneBalance.isFortuneBonus()) {
            int rounds = FortuneBalance.scaledLevel(random, level) + this.extraRounds;
            for (int i = 0; i < rounds; i++) {
                if (random.nextFloat() < this.probability) {
                    count++;
                }
            }
            cir.setReturnValue(count);
        }
    }
}
