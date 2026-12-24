package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantmentChanges;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Knockback nerf for mobs, see KnockbackMixin. */
@Mixin(Mob.class)
public class MobKnockbackMixin {
    @ModifyArg(method = "doHurtTarget", index = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private double indexed$knockback(double strength) {
        return EnchantmentChanges.areNerfsOn() ? strength - EnchantmentHelper.getKnockbackBonus((Mob) (Object) this) * 0.3 * 0.5 : strength;
    }
}
