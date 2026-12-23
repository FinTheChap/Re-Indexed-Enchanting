package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.CommonClass;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hostile mobs that spawned under the night sky (tagged in MobMixin) drop double XP. */
@Mixin(LivingEntity.class)
public class NightSpawnMixin {
    @ModifyReturnValue(method = "getExperienceReward", at = @At("RETURN"))
    private int indexed$doubleNightXp(int xp) {
        return ((LivingEntity) (Object) this).entityTags().contains(CommonClass.NIGHT_SPAWN_TAG) ? xp * 2 : xp;
    }
}
