package com.astrazoey.indexed.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Channeling II and higher: more lightning around the target. */
@Mixin(ThrownTrident.class)
public class ChannelingMixin {
    @Shadow private ItemStack tridentItem;

    @Inject(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LightningBolt;setCause(Lnet/minecraft/server/level/ServerPlayer;)V", shift = At.Shift.AFTER))
    private void indexed$moreLightning(EntityHitResult hit, CallbackInfo ci, @Local BlockPos blockPos) {
        ThrownTrident trident = (ThrownTrident) (Object) this;
        ServerLevel world = (ServerLevel) trident.level();
        int level = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.CHANNELING, this.tridentItem);
        int range = (int) (level * 1.5F);
        for (int i = 2; i <= (level - 1) * 2; i++) {
            BlockPos target = blockPos.offset(world.random.nextInt(range * 2) - range, 0, world.random.nextInt(range * 2) - range);
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.spawn(world, blockPos, MobSpawnType.TRIGGERED);
            if (bolt != null) {
                bolt.moveTo(Vec3.atBottomCenterOf(target));
                bolt.setCause(trident.getOwner() instanceof ServerPlayer player ? player : null);
            }
        }
    }
}
