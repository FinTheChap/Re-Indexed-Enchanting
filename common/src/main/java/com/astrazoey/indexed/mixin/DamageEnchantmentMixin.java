package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantmentChanges;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.enchantment.DamageEnchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DamageEnchantment.class)
public class DamageEnchantmentMixin {
    @ModifyReturnValue(method = "getDamageBonus", at = @At("RETURN"))
    private float indexed$sharpness(float vanilla, int level, MobType type) {
        return (Object) this == Enchantments.SHARPNESS && EnchantmentChanges.areNerfsOn() ? EnchantmentChanges.sharpnessDamage(level) : vanilla;
    }
}
