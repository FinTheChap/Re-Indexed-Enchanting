package com.astrazoey.indexed.registry;

import com.astrazoey.indexed.EnchantmentChanges;
import com.astrazoey.indexed.Enchants;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

public final class IndexedEnchantmentTags {

    /**
     * Enchantments that only come from their own loot. Indexed's random selection never picks them: the enchanting
     * table and Gilded Books (and the Enchanted boost built on them), and the replacement for Mending on
     * Overcharged loot. Empty by default (Dungeons and Taverns has no enchantments in 1.20.1); datapacks can add some.
     */
    public static final TagKey<Enchantment> LOOT_ONLY = TagKey.create(Registries.ENCHANTMENT,
            new ResourceLocation(Constants.MOD_ID, "loot_only"));

    private IndexedEnchantmentTags() {
    }

    public static boolean isLootOnly(Enchantment enchantment) {
        return Enchants.is(enchantment, LOOT_ONLY);
    }

    /** Enchantments the table only copies from shelf books, which always wear out: {@link #LOOT_ONLY} and those of other mods. */
    public static boolean isShelfOnly(Enchantment enchantment) {
        return isLootOnly(enchantment) || !EnchantmentChanges.isVanilla(enchantment) && enchantment != CommonClass.FORGERY;
    }

    /** Villager types with their own librarian books (tags indexed:trades/...). */
    public static final java.util.List<String> VILLAGER_BIOMES = java.util.List.of("desert", "jungle", "plains", "savanna", "snow", "swamp", "taiga");

    public static TagKey<Enchantment> biomeTrades(String villagerType) {
        return TagKey.create(Registries.ENCHANTMENT, CommonClass.id("trades/" + villagerType));
    }

    /** Books fished in a {@link com.astrazoey.indexed.Fishing#biome}. */
    public static TagKey<Enchantment> fishing(String biome) {
        return biome.equals("sea") ? TagKey.create(Registries.ENCHANTMENT, CommonClass.id("structure_books/fishing")) : biomeTrades(biome);
    }
}
