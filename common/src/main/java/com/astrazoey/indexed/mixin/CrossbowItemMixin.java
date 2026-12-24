package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.EnchantmentChanges;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(CrossbowItem.class)
public class CrossbowItemMixin {
    @Shadow
    private static List<ItemStack> getChargedProjectiles(ItemStack crossbow) {
        throw new AssertionError();
    }

    @Shadow
    private static void shootProjectile(Level level, LivingEntity shooter, InteractionHand hand, ItemStack crossbow, ItemStack projectile, float pitch, boolean creative, float speed, float divergence, float angle) {
        throw new AssertionError();
    }

    /** Each Multishot level adds 2 arrows; vanilla stops at 3. */
    @ModifyConstant(method = "tryLoadProjectiles", constant = @Constant(intValue = 3))
    private static int indexed$loadMore(int three, @Local(argsOnly = true) ItemStack crossbow) {
        return 1 + 2 * EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MULTISHOT, crossbow);
    }

    /** Vanilla shoots the first 3 arrows, 10 degrees apart. */
    @Inject(method = "performShooting", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;onCrossbowShot(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private static void indexed$shootMore(Level level, LivingEntity shooter, InteractionHand hand, ItemStack crossbow, float speed, float divergence, CallbackInfo ci) {
        List<ItemStack> projectiles = getChargedProjectiles(crossbow);
        boolean creative = shooter instanceof Player player && player.getAbilities().instabuild;
        for (int i = 3; i < projectiles.size(); i++) {
            float angle = 10.0F * ((i + 1) / 2);
            shootProjectile(level, shooter, hand, crossbow, projectiles.get(i), 1.0F, creative, speed, divergence, i % 2 == 1 ? -angle : angle);
        }
    }

    @Inject(method = "onCrossbowShot", at = @At("HEAD"))
    private static void multishotAdvancement(Level level, LivingEntity shooter, ItemStack crossbow, CallbackInfo ci) {
        if (shooter instanceof ServerPlayer player && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MULTISHOT, crossbow) >= 5) {
            CommonClass.MULTISHOT_CROSSBOW.trigger(player);
        }
    }

    @ModifyReturnValue(method = "getChargeDuration", at = @At("RETURN"))
    private static int indexed$chargeDuration(int vanilla, ItemStack crossbow) {
        return EnchantmentChanges.crossbowChargeTicks(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.QUICK_CHARGE, crossbow));
    }

    /** Levels above III have no sound of their own. */
    @ModifyVariable(method = "getStartSound", at = @At("HEAD"), argsOnly = true)
    private int indexed$startSound(int quickCharge) {
        return Math.min(quickCharge, 3);
    }
}
