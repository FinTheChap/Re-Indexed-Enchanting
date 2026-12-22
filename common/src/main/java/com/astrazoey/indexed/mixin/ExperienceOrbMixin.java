package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.Overcharge;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Predicate;

/**
 * Overcharged items never get Mending repairs. They are excluded when the orb picks an item to repair,
 * so the XP goes to other damaged Mending items, or to the player as normal.
 */
@Mixin(ExperienceOrb.class)
public class ExperienceOrbMixin {
    @ModifyArg(method = "repairPlayerItems", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getRandomItemWith(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Ljava/util/Optional;"),
            index = 2)
    private Predicate<ItemStack> indexed$skipOvercharged(Predicate<ItemStack> original) {
        return original.and(stack -> !Overcharge.isOvercharged(stack));
    }
}
