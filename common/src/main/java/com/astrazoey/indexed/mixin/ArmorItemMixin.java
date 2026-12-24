package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chainmail: 1 more armor point per piece. */
@Mixin(ArmorItem.class)
public class ArmorItemMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ArmorMaterial;getDefenseForType(Lnet/minecraft/world/item/ArmorItem$Type;)I"))
    private int indexed$chainmailBonus(int defense, @Local(argsOnly = true) ArmorMaterial material) {
        return material == ArmorMaterials.CHAIN && MechanicSettings.startup().chainmail_bonus ? defense + 1 : defense;
    }
}
