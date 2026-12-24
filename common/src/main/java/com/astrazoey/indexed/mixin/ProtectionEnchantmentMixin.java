package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blast Protection still protects from explosions, but no longer from their knockback. */
@Mixin(ProtectionEnchantment.class)
public class ProtectionEnchantmentMixin {
    @Inject(method = "getExplosionKnockbackAfterDampener", at = @At("HEAD"), cancellable = true)
    private static void indexed$keepKnockback(LivingEntity entity, double knockback, CallbackInfoReturnable<Double> cir) {
        if (MechanicSettings.get().blast_protection_change) {
            cir.setReturnValue(knockback);
        }
    }
}
