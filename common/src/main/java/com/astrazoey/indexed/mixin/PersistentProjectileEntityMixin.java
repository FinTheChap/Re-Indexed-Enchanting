package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantmentChanges;
import com.astrazoey.indexed.FlameArrow;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public class PersistentProjectileEntityMixin implements FlameArrow {
    /** Arrows don't know their bow in 1.20.1. */
    @Unique
    private int indexed$flameLevel;

    @Override
    public void indexed$setFlameLevel(int level) {
        this.indexed$flameLevel = level;
    }

    /** Bows of mobs. */
    @Inject(method = "setEnchantmentEffectsFromEntity", at = @At("TAIL"))
    private void indexed$mobFlame(LivingEntity shooter, float power, CallbackInfo ci) {
        this.indexed$flameLevel = EnchantmentHelper.getEnchantmentLevel(Enchantments.FLAMING_ARROWS, shooter);
    }

    /** Flame burns 2 seconds longer per level above I. */
    @ModifyArg(method = "onHitEntity", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/entity/Entity;setSecondsOnFire(I)V"))
    private int indexed$burnTime(int vanilla) {
        return vanilla + Math.max(0, this.indexed$flameLevel - 1) * 2;
    }

    /** Punch: a quarter weaker with the enchantment nerfs. */
    @ModifyConstant(method = "onHitEntity", constant = @Constant(doubleValue = 0.6))
    private double indexed$punch(double vanilla) {
        return EnchantmentChanges.areNerfsOn() ? vanilla * 0.75 : vanilla;
    }
}
