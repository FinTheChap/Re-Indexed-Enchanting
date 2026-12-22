package com.astrazoey.indexed.loot;

/**
 * Per-tier chest gear settings, stored in {@code config/indexed.json} under {@code loot_tiers}.
 * Field names are the JSON keys.
 */
public class LootTierSettings {
    /** Chance that a chest of this tier gets one roll of {@code indexed:gear/tier_N} (before the gear-chance multiplier). */
    public float gear_chance;
    /** Chance that an item from {@code indexed:gear/tier_N} is enchanted (before the enchant-chance multiplier). */
    public float gear_enchant_chance;
    /** Chance that unenchanted gear from the chest's own pools gets enchanted (before the enchant-chance multiplier). */
    public float existing_gear_enchant_chance;
    /** Enchanting level range used for both, like an enchanting table's level. */
    public int min_level;
    public int max_level;

    /** For Gson. A tier entry written without a field gets 0 for it (a 0 chance turns that part off). */
    public LootTierSettings() {
    }

    public LootTierSettings(float gearChance, float gearEnchantChance, float existingGearEnchantChance, int minLevel, int maxLevel) {
        this.gear_chance = gearChance;
        this.gear_enchant_chance = gearEnchantChance;
        this.existing_gear_enchant_chance = existingGearEnchantChance;
        this.min_level = minLevel;
        this.max_level = maxLevel;
    }

    /** Keeps the level range usable: at least 1, and min <= max. */
    public int minLevel() {
        return Math.max(1, Math.min(min_level, max_level));
    }

    public int maxLevel() {
        return Math.max(minLevel(), Math.max(min_level, max_level));
    }
}
