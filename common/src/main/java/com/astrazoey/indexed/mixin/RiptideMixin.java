package com.astrazoey.indexed.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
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
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TridentItem.class)
public class RiptideMixin extends Item {

    @org.spongepowered.asm.mixin.Unique
    private final ThreadLocal<ItemStack> tridentItem = new ThreadLocal<ItemStack>();
    @org.spongepowered.asm.mixin.Unique
    private final ThreadLocal<LivingEntity> tridentOwner = new ThreadLocal<LivingEntity>();

    public RiptideMixin(Properties settings) {
        super(settings);
    }

    @Inject(method="use", at = @At(value="RETURN", ordinal = 1), cancellable = true)
    public void allowRiptideUsage(Level world, Player user, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        ItemStack itemStack = user.getItemInHand(hand);
        if(EnchantmentHelper.getTridentSpinAttackStrength(itemStack, user) > 0) {
            user.startUsingItem(hand);
            cir.setReturnValue(InteractionResultHolder.consume(itemStack));

        }
    }

    @Redirect(method="releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isInWaterOrRain()Z"))
    public boolean allowRiptideToFireWithoutWater(Player playerEntity) {
        return true;
    }

    @Inject(method="releaseUsing", at = @At(value = "HEAD"))
    public void getVariables(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks, CallbackInfo ci) {
        tridentItem.set(stack);
        tridentOwner.set(user);
    }

    @ModifyConstant(method="releaseUsing", constant = @Constant(floatValue = 0.0f, ordinal = 0))
    public float denyRiptideEffectIfDryOrdinalZero(float constant) {
        if(tridentOwner.get().isInWaterOrRain()) {
            return 0F;
        } else {
            return 100F;
        }
    }

    @ModifyConstant(method="releaseUsing", constant = @Constant(floatValue = 0.0f, ordinal = 3))
    public float denyRiptideEffectIfDryOrdinalThree(float constant) {
        if(tridentOwner.get().isInWaterOrRain()) {
            return 0F;
        } else {
            return 100F;
        }
    }

    @Inject(method="releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"), cancellable = true)
    public void useRiptideIfDry(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks, CallbackInfo ci) {
        Player playerEntity = (Player)user;

        float riptideLevel = EnchantmentHelper.getTridentSpinAttackStrength(stack, user);


        if (riptideLevel > 0 && !playerEntity.isInWaterOrRain()) {
            //System.out.println("Trident has riptide but isn't touching water!");
            playerEntity.awardStat(Stats.ITEM_USED.get(this));

            ThrownTrident tridentEntity = new ThrownTrident(world, playerEntity, stack);
            tridentEntity.shootFromRotation(playerEntity, playerEntity.getXRot(), playerEntity.getYRot(), 0.0F, riptideLevel * 0.25f + 2.5f, 1.0F);
            if (playerEntity.hasInfiniteMaterials()) {
                tridentEntity.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            } else {
                playerEntity.getInventory().removeItem(stack);
            }
            world.addFreshEntity(tridentEntity);

            world.playSound((Player)null, tridentEntity, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            //System.out.println("Method cancelled");
            ci.cancel();
        }
    }
}

@Mixin(LivingEntity.class)
class RiptideChannelingMixin {


    //Allow channeling and riptide compat
    @Inject(method="checkAutoSpinAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;doAutoAttackOnTouch(Lnet/minecraft/world/entity/LivingEntity;)V"))
    public void applyLightningEffectToRiptide(AABB a, AABB b, CallbackInfo ci) {

        Entity entity = (Entity) (Object) this;

        if(EnchantmentHelper.getEnchantmentLevel(entity.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.CHANNELING), (LivingEntity) entity) > 0) {
            if (((LivingEntity) (Object) this).level().canSeeSky(((LivingEntity) (Object) this).blockPosition())) {
                LightningBolt lightningEntity = EntityType.LIGHTNING_BOLT.create(((LivingEntity) (Object) this).level());
                assert lightningEntity != null;
                lightningEntity.moveTo(Vec3.atBottomCenterOf(((LivingEntity) (Object) this).blockPosition()));
                lightningEntity.setCause(entity instanceof ServerPlayer ? (ServerPlayer)entity : null);
                ((LivingEntity) (Object) this).level().addFreshEntity(lightningEntity);
                SoundEvent soundEvent = SoundEvents.TRIDENT_THUNDER.value();
                ((LivingEntity) (Object) this).playSound(soundEvent, 5.0F, 1.0F);
            }

        }
    }



}
