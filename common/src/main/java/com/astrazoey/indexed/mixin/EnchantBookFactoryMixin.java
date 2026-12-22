package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.CommonClass;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Villager enchanted books are capped at level II when villager nerfs are enabled.
 * <p>
 * Villager trades are data-driven since 26.x: librarian books use {@code minecraft:enchant_randomly}
 * with {@code include_additional_cost_component: true}. That flag is only set by trades, so it is
 * used to leave loot-table enchant_randomly (themed loot books) untouched.
 * (The old target, VillagerTrades$EnchantBookForEmeralds, no longer exists.)
 */
@Mixin(EnchantRandomlyFunction.class)
public class EnchantBookFactoryMixin {

    @Shadow @Final private boolean includeAdditionalCostComponent;

    @Redirect(method = "enchantItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"))
    private int indexed$capVillagerBookLevel(Enchantment enchantment) {
        int maxLevel = enchantment.getMaxLevel();
        if (this.includeAdditionalCostComponent && maxLevel > 2 && CommonClass.getConfig().isEnableVillagerNerfs()) {
            return 2;
        }
        return maxLevel;
    }
}
