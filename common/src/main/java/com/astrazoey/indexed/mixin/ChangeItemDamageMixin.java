package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.Overcharge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Overcharged gear is never repaired by enchantments: a negative {@code minecraft:change_item_damage}
 * (e.g. D&T's Photosynthesis) does nothing on it, matching the no-Mending-repair rule. Durability costs
 * (positive amounts) still apply.
 */
@Mixin(ChangeItemDamage.class)
public class ChangeItemDamageMixin {

    @Shadow @Final private LevelBasedValue amount;

    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void indexed$noRepairOnOvercharged(ServerLevel serverLevel, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position, CallbackInfo ci) {
        if (this.amount.calculate(enchantmentLevel) < 0 && Overcharge.isOvercharged(item.itemStack())) {
            ci.cancel();
        }
    }
}
