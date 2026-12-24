package com.astrazoey.indexed.registry;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Constants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

public final class IndexedEnchantmentTags {

    /**
     * Enchantments that only come from their own loot. Indexed's random selection never picks them: the enchanting
     * table and Gilded Books (and the Enchanted boost built on them), and the replacement for Mending on
     * Overcharged loot. Holds every Dungeons and Taverns enchantment by default (optional entries); datapacks can add more.
     */
    public static final TagKey<Enchantment> LOOT_ONLY = TagKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "loot_only"));

    private IndexedEnchantmentTags() {
    }

    public static boolean isLootOnly(Holder<Enchantment> enchantment) {
        return enchantment.is(LOOT_ONLY);
    }

    /** Enchantments the table only copies from shelf books, which always wear out: {@link #LOOT_ONLY} and those of other mods. */
    public static boolean isShelfOnly(Holder<Enchantment> enchantment) {
        return isLootOnly(enchantment) || enchantment.unwrapKey().map(key -> key.location().getNamespace())
                .filter(mod -> !mod.equals(ResourceLocation.DEFAULT_NAMESPACE) && !mod.equals(Constants.MOD_ID)).isPresent();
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
