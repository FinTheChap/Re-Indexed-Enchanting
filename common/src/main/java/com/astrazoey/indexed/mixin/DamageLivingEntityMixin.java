package com.astrazoey.indexed.mixin;

import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.At;
import com.astrazoey.indexed.EnchantmentChanges;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LivingEntity.class)
public class DamageLivingEntityMixin {

    @ModifyConstant(method = "hurt", constant = @Constant(intValue = 20, ordinal = 0))
    public int changeIFrames(int constant, @Local(ordinal = 0, argsOnly = true) final DamageSource source, @Local(ordinal = 0, argsOnly = true) final float amount) {

        int invulnerableTime = constant;

        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            invulnerableTime = 0;
        }

        return invulnerableTime;
    }


    @ModifyArg(method = "getDamageAfterMagicAbsorb", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterMagicAbsorb(FF)F"))
    private float indexed$protection(float points, @Local(argsOnly = true) DamageSource source) {
        return EnchantmentChanges.protection(points, ((LivingEntity) (Object) this).getArmorSlots(), source);
    }
}
