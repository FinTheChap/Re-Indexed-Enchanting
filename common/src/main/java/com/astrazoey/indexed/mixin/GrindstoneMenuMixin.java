package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.EnchantCosts;
import com.astrazoey.indexed.registry.IndexedDataComponents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Removing enchantments costs a quarter of the item's durability, but never breaks it. */
@Mixin(GrindstoneMenu.class)
public class GrindstoneMenuMixin {
    @ModifyReturnValue(method = "computeResult", at = @At("RETURN"))
    private ItemStack indexed$wearDown(ItemStack result, ItemStack input, ItemStack additional) {
        result.remove(IndexedDataComponents.TABLE_ENCHANTED);
        MechanicSettings settings = MechanicSettings.get();
        if (settings.new_grindstone && result.isDamageableItem() && EnchantCosts.total(input) + EnchantCosts.total(additional) > 0) {
            result.setDamageValue(Math.min(result.getDamageValue() + Math.ceilDiv(result.getMaxDamage() * settings.grindstone_durability_cost, 100), result.getMaxDamage() - 1));
        }
        return result;
    }
}
