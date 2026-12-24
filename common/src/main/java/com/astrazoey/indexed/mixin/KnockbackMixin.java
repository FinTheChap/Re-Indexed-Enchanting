package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantmentChanges;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

/** Knockback nerf for players: 0.7 per level. Vanilla counts in whole levels, so the strength of each push is scaled. */
@Mixin(Player.class)
public class KnockbackMixin {
    @ModifyConstant(method = "attack", constant = @Constant(floatValue = 0.5F),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z", ordinal = 0),
                    to = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;push(DDD)V")))
    private float indexed$knockback(float half) {
        Player player = (Player) (Object) this;
        int level = EnchantmentHelper.getKnockbackBonus(player);
        if (level <= 0 || !EnchantmentChanges.areNerfsOn()) {
            return half;
        }
        int sprint = player.isSprinting() && player.getAttackStrengthScale(0.5F) > 0.9F ? 1 : 0;
        return half * (level * 0.7F + sprint) / (level + sprint);
    }
}
