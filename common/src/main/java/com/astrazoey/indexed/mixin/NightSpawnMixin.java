package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hostile mobs that spawned under the night sky (tagged in MobMixin) drop more XP. */
@Mixin(LivingEntity.class)
public class NightSpawnMixin {
    @ModifyExpressionValue(method = "dropExperience", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getExperienceReward()I"))
    private int indexed$doubleNightXp(int xp) {
        MechanicSettings settings = MechanicSettings.get();
        return settings.night_xp && ((LivingEntity) (Object) this).getTags().contains(CommonClass.NIGHT_SPAWN_TAG) ? xp * settings.night_xp_multiplier : xp;
    }
}
