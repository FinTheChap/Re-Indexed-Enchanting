package com.astrazoey.indexed;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.Map;
import java.util.Set;

/**
 * Vanilla enchantment changes: level V caps, no mutual exclusivity (except Fortune/Silk Touch), rarity changes, and
 * the numbers of the optional enchantment nerfs. Enchantments are code in 1.20.1, so mixins ask this class.
 */
public final class EnchantmentChanges {
    private static final Set<Enchantment> LEVEL_FIVE = Set.of(
            Enchantments.AQUA_AFFINITY, Enchantments.CHANNELING, Enchantments.MOB_LOOTING, Enchantments.FALL_PROTECTION,
            Enchantments.DEPTH_STRIDER, Enchantments.FIRE_ASPECT, Enchantments.FROST_WALKER, Enchantments.FISHING_LUCK,
            Enchantments.FISHING_SPEED, Enchantments.POWER_ARROWS, Enchantments.FIRE_PROTECTION,
            Enchantments.PROJECTILE_PROTECTION, Enchantments.BLAST_PROTECTION, Enchantments.RESPIRATION,
            Enchantments.RIPTIDE, Enchantments.SOUL_SPEED, Enchantments.SWEEPING_EDGE, Enchantments.THORNS,
            Enchantments.UNBREAKING, Enchantments.FLAMING_ARROWS, Enchantments.IMPALING, Enchantments.INFINITY_ARROWS,
            Enchantments.KNOCKBACK, Enchantments.LOYALTY, Enchantments.MENDING, Enchantments.MULTISHOT,
            Enchantments.PIERCING, Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.PUNCH_ARROWS,
            Enchantments.QUICK_CHARGE, Enchantments.BLOCK_FORTUNE, Enchantments.SWIFT_SNEAK);
    private static final Map<Enchantment, Enchantment.Rarity> RARITY = Map.of(
            Enchantments.IMPALING, Enchantment.Rarity.UNCOMMON,
            Enchantments.PIERCING, Enchantment.Rarity.UNCOMMON,
            Enchantments.LOYALTY, Enchantment.Rarity.RARE,
            Enchantments.QUICK_CHARGE, Enchantment.Rarity.RARE,
            Enchantments.SILK_TOUCH, Enchantment.Rarity.RARE,
            Enchantments.MULTISHOT, Enchantment.Rarity.VERY_RARE);

    private EnchantmentChanges() {
    }

    public static int maxLevel(Enchantment enchantment, int vanilla) {
        return LEVEL_FIVE.contains(enchantment) ? 5 : vanilla;
    }

    public static Enchantment.Rarity rarity(Enchantment enchantment, Enchantment.Rarity vanilla) {
        return RARITY.getOrDefault(enchantment, vanilla);
    }

    /** Vanilla's enchantments fit together, except Fortune and Silk Touch. */
    public static boolean areCompatible(Enchantment a, Enchantment b) {
        return a != b && !(isMining(a) && isMining(b));
    }

    private static boolean isMining(Enchantment enchantment) {
        return enchantment == Enchantments.BLOCK_FORTUNE || enchantment == Enchantments.SILK_TOUCH;
    }

    public static boolean isVanilla(Enchantment enchantment) {
        ResourceLocation id = BuiltInRegistries.ENCHANTMENT.getKey(enchantment);
        return id != null && id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE);
    }

    public static boolean areNerfsOn() {
        return CommonClass.getConfig() != null && CommonClass.getConfig().isEnableEnchantmentNerfs();
    }

    public static float sharpnessDamage(int level) {
        return 1.0F + 0.4F * (level - 1);
    }

    /** Protection's nerf gives half a point per level; vanilla adds up whole ones, so the difference is taken off the sum. */
    public static float protection(float vanillaSum, Iterable<ItemStack> armor, DamageSource source) {
        if (!areNerfsOn() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return vanillaSum;
        }
        int levels = 0;
        for (ItemStack stack : armor) {
            levels += EnchantmentHelper.getItemEnchantmentLevel(Enchantments.ALL_DAMAGE_PROTECTION, stack);
        }
        return vanillaSum - levels * 0.5F;
    }

    /** Ticks to load a crossbow; never 0, as the pull is divided by it. */
    public static int crossbowChargeTicks(int quickCharge) {
        return Math.max(1, 25 - (areNerfsOn() ? 4 : 5) * quickCharge);
    }

    /** Infinity I has a 60% chance to keep the arrow, +10% per level (100% at V). */
    public static double infinityChance(int level) {
        return level <= 0 ? 0 : 0.5 + level * 0.1;
    }

    /** Mending repairs 2 more durability per level with each orb. */
    public static int mendingRepair(int level, int xp) {
        return xp + 2 * level;
    }
}
