package com.astrazoey.indexed.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Riptide tridents can be thrown while dry. */
@Mixin(TridentItem.class)
public class RiptideMixin {
    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isInWaterOrRain()Z"))
    private boolean allowRiptideUsage(Player player) {
        return true;
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void useRiptideIfDry(ItemStack stack, Level level, LivingEntity user, int remainingUseTicks, CallbackInfo ci) {
        int riptide = EnchantmentHelper.getRiptide(stack);
        if (riptide <= 0 || !(user instanceof Player player) || player.isInWaterOrRain() || stack.getUseDuration() - remainingUseTicks < 10) {
            return;
        }
        ci.cancel();
        if (level.isClientSide()) {
            return;
        }
        player.awardStat(Stats.ITEM_USED.get((Item) (Object) this));
        ThrownTrident trident = new ThrownTrident(level, player, stack);
        trident.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.5F + 0.1875F * (riptide + 1), 1.0F);
        if (player.getAbilities().instabuild) {
            trident.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        } else {
            player.getInventory().removeItem(stack);
        }
        level.addFreshEntity(trident);
        level.playSound(null, trident, SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}

@Mixin(LivingEntity.class)
class RiptideChannelingMixin {
    //Allow channeling and riptide compat
    @Inject(method = "checkAutoSpinAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;doAutoAttackOnTouch(Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void applyLightningEffectToRiptide(AABB a, AABB b, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        BlockPos pos = entity.blockPosition();
        if (EnchantmentHelper.getEnchantmentLevel(Enchantments.CHANNELING, entity) > 0 && entity.level().canSeeSky(pos)) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(entity.level());
            if (bolt != null) {
                bolt.moveTo(Vec3.atBottomCenterOf(pos));
                bolt.setCause(entity instanceof ServerPlayer player ? player : null);
                entity.level().addFreshEntity(bolt);
                entity.playSound(SoundEvents.TRIDENT_THUNDER, 5.0F, 1.0F);
            }
        }
    }
}
