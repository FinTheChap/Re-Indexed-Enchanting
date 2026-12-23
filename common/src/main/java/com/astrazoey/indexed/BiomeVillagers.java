package com.astrazoey.indexed;

import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

/**
 * The villager type of biomes added by mods and datapacks. Vanilla only knows its own biomes and calls all others plains.
 * <p>
 * Datapacks can decide with the biome tags {@code indexed:villager_type/<desert, jungle, plains, savanna, snow, swamp or taiga>}.
 */
public final class BiomeVillagers {

    private static final List<ResourceKey<VillagerType>> TYPES = List.of(VillagerType.SNOW, VillagerType.JUNGLE, VillagerType.SWAMP,
            VillagerType.DESERT, VillagerType.SAVANNA, VillagerType.TAIGA, VillagerType.PLAINS);

    private BiomeVillagers() {
    }

    public static ResourceKey<VillagerType> typeOf(Holder<Biome> biome) {
        for (ResourceKey<VillagerType> type : TYPES) {
            if (biome.is(tag(CommonClass.id("villager_type/" + type.identifier().getPath())))) {
                return type;
            }
        }
        // Convention of the Biome Tag Villagers mod, also shipped by Terralith
        for (ResourceKey<VillagerType> type : TYPES) {
            String name = type == VillagerType.SNOW ? "snowy" : type.identifier().getPath();
            if (biome.is(tag(Identifier.fromNamespaceAndPath("biome_tag_villagers", "villager_" + name)))) {
                return type;
            }
        }
        if (biome.is(BiomeTags.IS_NETHER) || biome.is(BiomeTags.IS_END) || biome.is(common("cave"))) {
            return VillagerType.PLAINS; // like vanilla's
        }
        if (biome.is(common("snowy"))) {
            return VillagerType.SNOW;
        }
        if (biome.is(BiomeTags.IS_JUNGLE) || biome.is(common("jungle"))) {
            return VillagerType.JUNGLE;
        }
        if (biome.is(common("swamp"))) {
            return VillagerType.SWAMP;
        }
        if (biome.is(common("desert")) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(common("badlands"))) {
            return VillagerType.DESERT;
        }
        if (biome.is(BiomeTags.IS_SAVANNA) || biome.is(common("savanna"))) {
            return VillagerType.SAVANNA;
        }
        if (biome.is(BiomeTags.IS_TAIGA) || biome.is(common("taiga"))) {
            return VillagerType.TAIGA;
        }
        return byTemperature(biome.value().getBaseTemperature());
    }

    /** The name of a villager type with books and catches. Types added by other mods have none, so they use the type that fits the biome. */
    public static String knownType(ResourceKey<VillagerType> type, Holder<Biome> biome) {
        String name = type.identifier().getPath();
        return IndexedEnchantmentTags.VILLAGER_BIOMES.contains(name) ? name : typeOf(biome).identifier().getPath();
    }

    /** Vanilla: snowy biomes 0 and below, taigas 0.2 to 0.3, plains 0.8, jungles 0.95, savannas and deserts 2. */
    static ResourceKey<VillagerType> byTemperature(float temperature) {
        if (temperature < 0.15F) {
            return VillagerType.SNOW;
        }
        if (temperature < 0.35F) {
            return VillagerType.TAIGA;
        }
        return temperature < 1 ? VillagerType.PLAINS : temperature < 1.5F ? VillagerType.SAVANNA : VillagerType.DESERT;
    }

    private static TagKey<Biome> common(String name) {
        return tag(Identifier.fromNamespaceAndPath("c", "is_" + name));
    }

    private static TagKey<Biome> tag(Identifier id) {
        return TagKey.create(Registries.BIOME, id);
    }
}
