package com.astrazoey.indexed.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.world.Container;
import com.astrazoey.indexed.Enchants;
import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.EnchantCosts;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Removing enchantments costs a quarter of the item's durability, but never breaks it. */
@Mixin(GrindstoneMenu.class)
public class GrindstoneMenuMixin {
    @Shadow @Final Container repairSlots;

    @ModifyReturnValue(method = "removeNonCurses", at = @At("RETURN"))
    private ItemStack indexed$wearDown(ItemStack result) {
        Enchants.clearTableLevelsPaid(result);
        MechanicSettings settings = MechanicSettings.get();
        if (settings.new_grindstone && result.isDamageableItem() && EnchantCosts.total(this.repairSlots.getItem(0)) + EnchantCosts.total(this.repairSlots.getItem(1)) > 0) {
            result.setDamageValue(Math.min(result.getDamageValue() + Enchants.ceilDiv(result.getMaxDamage() * settings.grindstone_durability_cost, 100), result.getMaxDamage() - 1));
        }
        return result;
    }
}
