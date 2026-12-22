package com.astrazoey.indexed;

import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Fortune I-V rebalance (only while {@code enable_enchantment_nerfs} is on).
 * <ul>
 *     <li><b>ore_drops</b> (ores): each Fortune level is an independent 25% roll for one extra multiple of the drop.
 *     Average multiplier = 1 + 0.25 x level (1.25x ... 2.25x), maximum = level + 1 (Fortune III still caps at 4x).</li>
 *     <li><b>Every other Fortune bonus</b> (binomial crops, uniform glowstone/melon/etc., table_bonus chances such as
 *     gravel-flint and leaves-saplings): the level is scaled by 3/5 with stochastic rounding, so Fortune V behaves
 *     exactly like vanilla Fortune III and lower levels interpolate between vanilla levels.
 *     These formulas are linear in the level (or a chance table), so the average scales exactly.</li>
 * </ul>
 * Looting and other enchantments using apply_bonus / table_bonus are untouched.
 */
public final class FortuneBalance {

    /** Chance per Fortune level for one extra multiple of an ore drop. */
    public static final float ORE_CHANCE_PER_LEVEL = 0.25F;
    /** Non-ore formulas use level x SCALE_NUM / SCALE_DEN: Fortune V == vanilla Fortune III. */
    private static final int SCALE_NUM = 3;
    private static final int SCALE_DEN = 5;

    /** Set by ApplyBonusCount.run for the formula it is about to evaluate. */
    private static final ThreadLocal<Boolean> FORTUNE_BONUS = ThreadLocal.withInitial(() -> false);

    private FortuneBalance() {
    }

    public static boolean isActive(Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.FORTUNE) && CommonClass.getConfig() != null && CommonClass.getConfig().isEnableEnchantmentNerfs();
    }

    public static void setFortuneBonus(boolean active) {
        FORTUNE_BONUS.set(active);
    }

    public static boolean isFortuneBonus() {
        return FORTUNE_BONUS.get();
    }

    /** Rebalanced ore_drops formula. */
    public static int oreDrops(RandomSource random, int count, int level) {
        if (level <= 0) {
            return count;
        }
        int bonus = 0;
        for (int i = 0; i < level; i++) {
            if (random.nextFloat() < ORE_CHANCE_PER_LEVEL) {
                bonus++;
            }
        }
        return count * (bonus + 1);
    }

    /** Level x 3/5 with stochastic rounding (I: 0-1, II: 1-2, III: 1-2, IV: 2-3, V: 3). */
    public static int scaledLevel(RandomSource random, int level) {
        if (level <= 0) {
            return level;
        }
        int scaled = level * SCALE_NUM;
        int base = scaled / SCALE_DEN;
        int remainder = scaled % SCALE_DEN;
        return remainder > 0 && random.nextInt(SCALE_DEN) < remainder ? base + 1 : base;
    }
}
