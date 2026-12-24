package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Splash awkward potion + sculk = Bottle o' Enchanting. Brewing has no recipe files in 1.21.11, and its mixes can't ask for one potion of one bottle type. */
@Mixin(PotionBrewing.class)
public class PotionBrewingMixin {

    @Unique
    private static boolean indexed$isReagent(ItemStack stack) {
        return stack.is(Items.SCULK) && MechanicSettings.get().xp_bottle_recipes;
    }

    @Unique
    private static boolean indexed$makesXpBottle(ItemStack input, ItemStack reagent) {
        return indexed$isReagent(reagent) && input.is(Items.SPLASH_POTION)
                && input.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.AWKWARD);
    }

    @Inject(method = "isIngredient", at = @At("HEAD"), cancellable = true)
    private void indexed$sculkIsReagent(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (indexed$isReagent(stack)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hasMix", at = @At("HEAD"), cancellable = true)
    private void indexed$hasXpBottle(ItemStack input, ItemStack reagent, CallbackInfoReturnable<Boolean> cir) {
        if (indexed$makesXpBottle(input, reagent)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mix", at = @At("HEAD"), cancellable = true)
    private void indexed$brewXpBottle(ItemStack reagent, ItemStack input, CallbackInfoReturnable<ItemStack> cir) {
        if (indexed$makesXpBottle(input, reagent)) {
            cir.setReturnValue(new ItemStack(Items.EXPERIENCE_BOTTLE));
        }
    }
}
