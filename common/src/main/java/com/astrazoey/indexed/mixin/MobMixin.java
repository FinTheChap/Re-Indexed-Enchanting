package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.MobGear;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public class MobMixin {

    /** Remembers hostile mobs that spawned naturally under the night sky (see NightSpawnMixin). */
    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void indexed$tagNightSpawn(ServerLevelAccessor accessor, DifficultyInstance difficulty, EntitySpawnReason reason,
                                       SpawnGroupData groupData, CallbackInfoReturnable<SpawnGroupData> cir) {
        Mob mob = (Mob) (Object) this;
        ServerLevel level = accessor.getLevel();
        // Thunderstorms are dark too; monsters only burn by day, so that tells them apart
        if (reason == EntitySpawnReason.NATURAL && mob instanceof Enemy && level.isDarkOutside()
                && !level.environmentAttributes().getDimensionValue(EnvironmentAttributes.MONSTERS_BURN) && level.canSeeSky(mob.blockPosition())) {
            mob.addTag(CommonClass.NIGHT_SPAWN_TAG);
        }
    }

    /** Each armor piece gets its own material, with vanilla's odds, instead of one for the whole set. */
    @ModifyArg(method = "populateDefaultEquipmentSlots", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Mob;getEquipmentForSlot(Lnet/minecraft/world/entity/EquipmentSlot;I)Lnet/minecraft/world/item/Item;"))
    private int indexed$mixMaterials(int armorType, @Local(argsOnly = true) RandomSource random) {
        return MechanicSettings.get().varied_mob_gear ? MobGear.randomArmorType(random) : armorType;
    }

    @ModifyArg(method = "populateDefaultEquipmentSlots", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Mob;setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;)V"))
    private ItemStack indexed$trimArmor(ItemStack armor, @Local(argsOnly = true) RandomSource random) {
        return MobGear.maybeTrim(armor, ((Mob) (Object) this).registryAccess(), random);
    }
}
