package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.FortuneBalance;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells the formula mixins (OreDrops/FortuneBinomial/FortuneUniform) whether the bonus about to be calculated
 * is Fortune with the rebalance on. Set on every run, so Looting or any other apply_bonus user stays vanilla.
 */
@Mixin(ApplyBonusCount.class)
public class FortuneBonusMixin {
    @Shadow @Final private Holder<Enchantment> enchantment;

    @Inject(method = "run", at = @At("HEAD"))
    private void indexed$markFortune(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        FortuneBalance.setFortuneBonus(FortuneBalance.isActive(this.enchantment));
    }
}
