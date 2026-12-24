package com.astrazoey.indexed;

import com.astrazoey.indexed.registry.IndexedDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;

/**
 * XP level prices of enchantments. Separate from enchanting slots (ItemMixin), which still count one per level.
 */
public final class EnchantCosts {

    private EnchantCosts() {
    }

    /** Rises with the square of the level; the max level costs 7 + max level (I-V: 1, 2, 5, 8, 12). */
    public static int cost(int level, int maxLevel) {
        return Math.ceilDiv((7 + maxLevel) * level * level, maxLevel * maxLevel);
    }

    /** Curses are free. */
    public static int cost(Holder<Enchantment> enchantment, int level) {
        return enchantment.is(EnchantmentTags.CURSE) ? 0 : cost(level, enchantment.value().getMaxLevel());
    }

    public static int total(ItemEnchantments enchantments) {
        int total = 0;
        for (var entry : enchantments.entrySet()) {
            total += cost(entry.getKey(), entry.getIntValue());
        }
        return total;
    }

    /** Works for gear and enchanted books. */
    public static int total(ItemStack stack) {
        return total(EnchantmentHelper.getEnchantmentsForCrafting(stack));
    }

    /** Combining: the output's total, 1 to 30, minus 5 per Forgery level (both configurable) (never below 1). */
    public static int combineLevels(int total, int forgeryLevel, MechanicSettings settings) {
        return Math.max(1, Math.min(total, settings.anvil_max_cost) - forgeryLevel * settings.forgery_discount);
    }

    /** Grindstone: a fifth of the total as levels of XP. With enchantments from the table a tenth, and never more than was paid. */
    public static int grindstoneXp(int total, @Nullable Integer tableLevelsPaid, int xpPerLevel, MechanicSettings settings) {
        return tableLevelsPaid == null ? total * xpPerLevel * settings.grindstone_xp / 100 : Math.min(total * xpPerLevel * settings.grindstone_table_xp / 100, tableLevelsPaid * xpPerLevel);
    }

    /** The table levels paid for a combined item. Enchantments from elsewhere count for a tenth of their price. */
    public static int tableLevelsPaid(ItemStack stack) {
        return stack.getOrDefault(IndexedDataComponents.TABLE_ENCHANTED, total(stack) / 10);
    }

    /** Repairing with the item's own material: half the total, rounded up, with the same limits. */
    public static int repairLevels(int total, int forgeryLevel, MechanicSettings settings) {
        return combineLevels(Math.ceilDiv(total, 2), forgeryLevel, settings);
    }
}
