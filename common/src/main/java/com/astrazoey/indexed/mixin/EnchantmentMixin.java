package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantmentChanges;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** See EnchantmentChanges. */
@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
    @Shadow
    protected abstract boolean checkCompatibility(Enchantment other);

    @ModifyReturnValue(method = "getRarity", at = @At("RETURN"))
    private Enchantment.Rarity indexed$rarity(Enchantment.Rarity vanilla) {
        return EnchantmentChanges.rarity((Enchantment) (Object) this, vanilla);
    }

    /** Fire Aspect also fits on axes. */
    @ModifyReturnValue(method = "canEnchant", at = @At("RETURN"))
    private boolean indexed$fireAspectOnAxes(boolean vanilla, ItemStack stack) {
        return vanilla || (Object) this == Enchantments.FIRE_ASPECT && stack.getItem() instanceof AxeItem;
    }

    /** Enchantments of other mods still decide for themselves what they fit with. */
    @Inject(method = "isCompatibleWith", at = @At("HEAD"), cancellable = true)
    private void indexed$fitTogether(Enchantment other, CallbackInfoReturnable<Boolean> cir) {
        Enchantment self = (Enchantment) (Object) this;
        boolean vanilla = EnchantmentChanges.isVanilla(self);
        boolean otherVanilla = EnchantmentChanges.isVanilla(other);
        if (vanilla && otherVanilla) {
            cir.setReturnValue(EnchantmentChanges.areCompatible(self, other));
        } else if (vanilla) {
            cir.setReturnValue(((EnchantmentMixin) (Object) other).checkCompatibility(self));
        } else if (otherVanilla) {
            cir.setReturnValue(this.checkCompatibility(other));
        }
    }
}
