package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.FortuneBalance;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * table_bonus (gravel->flint, leaves->saplings/apples, ...): Fortune level scaled by 3/5, so Fortune V uses the
 * same chance entry as vanilla Fortune III. Vanilla already clamps the index to the last entry, so IV/V can't overflow.
 */
@Mixin(BonusLevelTableCondition.class)
public class FortuneTableBonusMixin {
    @Redirect(method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemInstance;)I"))
    private int indexed$scaleFortune(Holder<Enchantment> enchantment, ItemInstance tool, LootContext context) {
        int level = EnchantmentHelper.getItemEnchantmentLevel(enchantment, tool);
        return FortuneBalance.isActive(enchantment) ? FortuneBalance.scaledLevel(context.getRandom(), level) : level;
    }
}
