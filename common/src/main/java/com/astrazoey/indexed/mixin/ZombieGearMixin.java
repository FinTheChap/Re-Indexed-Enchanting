package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.MobGear;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Zombies are armed as often as in vanilla, with more kinds of weapons. */
@Mixin(Zombie.class)
public class ZombieGearMixin {
    @ModifyArg(method = "populateDefaultEquipmentSlots", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/zombie/Zombie;setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;)V"))
    private ItemStack indexed$varyGear(ItemStack original, @Local(argsOnly = true) RandomSource random) {
        return MechanicSettings.get().varied_mob_gear ? MobGear.zombieWeapon(random) : original;
    }
}
