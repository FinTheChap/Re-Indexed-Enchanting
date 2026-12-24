package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Mobs drop their equipment 15% of the time instead of 8.5%. */
@Mixin(Mob.class)
public class DropChancesMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(floatValue = 0.085F), require = 3)
    private static float indexed$equipmentDropChance(float vanilla) {
        MechanicSettings settings = MechanicSettings.startup();
        return settings.higher_drop_chance ? settings.mob_drop_chance / 100F : vanilla;
    }
}
