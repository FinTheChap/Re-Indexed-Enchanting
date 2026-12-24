package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MobGear;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Piglin armor can have trims too; it stays golden. */
@Mixin(Piglin.class)
public class PiglinGearMixin {
    @ModifyArg(method = "maybeWearArmor", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/piglin/Piglin;setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;)V"))
    private ItemStack indexed$varyGear(ItemStack original, @Local(argsOnly = true) RandomSource random) {
        return MobGear.maybeTrim(original, ((Piglin) (Object) this).level().registryAccess(), random);
    }
}
