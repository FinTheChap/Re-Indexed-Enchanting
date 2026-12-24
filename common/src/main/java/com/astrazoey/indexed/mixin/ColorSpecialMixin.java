package com.astrazoey.indexed.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Single level enchantments have a green name. */
@Mixin(Enchantment.class)
public class ColorSpecialMixin {
    @ModifyReturnValue(method = "getFullname", at = @At("RETURN"))
    private Component colorSpecialEnchantments(Component name, int level) {
        Enchantment enchantment = (Enchantment) (Object) this;
        return level == 1 && enchantment.getMaxLevel() == 1 && !enchantment.isCurse()
                ? Component.translatable(enchantment.getDescriptionId()).withStyle(ChatFormatting.DARK_GREEN) : name;
    }
}
