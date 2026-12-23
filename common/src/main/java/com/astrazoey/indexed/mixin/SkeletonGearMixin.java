package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MobGear;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Some skeletons carry a melee weapon instead of a bow. */
@Mixin(AbstractSkeleton.class)
public class SkeletonGearMixin {
    @ModifyArg(method = "populateDefaultEquipmentSlots", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/skeleton/AbstractSkeleton;setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;)V"))
    private ItemStack indexed$varyGear(ItemStack original, @Local(argsOnly = true) RandomSource random) {
        return MobGear.skeletonWeapon(original, random);
    }
}
