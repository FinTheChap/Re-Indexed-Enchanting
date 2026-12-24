package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantmentChanges;
import com.astrazoey.indexed.FlameArrow;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BowItem.class)
public class BowItemMixin {
    /** Infinity only has a chance to keep the arrow. The server decides; the client waits for its inventory update. */
    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"))
    private int indexed$keepArrow(Enchantment infinity, ItemStack bow, Operation<Integer> original, @Local(argsOnly = true) LivingEntity shooter) {
        int level = original.call(infinity, bow);
        if (level <= 0 || shooter.getProjectile(bow).isEmpty()) {
            return 0;
        }
        return shooter.level().isClientSide() || EnchantmentChanges.infinityChance(level) > shooter.getRandom().nextDouble() ? level : 0;
    }

    /** Like in newer versions, Infinity also keeps tipped and spectral arrows. */
    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean indexed$keepAnyArrow(ItemStack arrow, Item item, Operation<Boolean> original, @Local(argsOnly = true) LivingEntity shooter) {
        return original.call(arrow, item) || shooter instanceof Player player && !player.getAbilities().instabuild;
    }

    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;setSecondsOnFire(I)V"))
    private void indexed$rememberFlame(AbstractArrow arrow, int seconds, Operation<Void> original, @Local(argsOnly = true) ItemStack bow) {
        original.call(arrow, seconds);
        ((FlameArrow) arrow).indexed$setFlameLevel(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, bow));
    }
}
