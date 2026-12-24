package com.astrazoey.indexed;

import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

/**
 * The villager type of biomes added by mods and datapacks. Vanilla only knows its own biomes and calls all others plains.
 * <p>
 * Datapacks can decide with the biome tags {@code indexed:villager_type/<desert, jungle, plains, savanna, snow, swamp or taiga>}.
 */
public final class BiomeVillagers {

    private static final List<VillagerType> TYPES = List.of(VillagerType.SNOW, VillagerType.JUNGLE, VillagerType.SWAMP,
            VillagerType.DESERT, VillagerType.SAVANNA, VillagerType.TAIGA, VillagerType.PLAINS);

    private BiomeVillagers() {
    }

    public static VillagerType typeOf(Holder<Biome> biome) {
        for (VillagerType type : TYPES) {
            if (biome.is(tag(CommonClass.id("villager_type/" + name(type))))) {
                return type;
            }
        }
        // Convention of the Biome Tag Villagers mod, also shipped by Terralith
        for (VillagerType type : TYPES) {
            String name = type == VillagerType.SNOW ? "snowy" : name(type);
            if (biome.is(tag(ResourceLocation.fromNamespaceAndPath("biome_tag_villagers", "villager_" + name)))) {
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
    public static String knownType(VillagerType type, Holder<Biome> biome) {
        String name = name(type);
        return IndexedEnchantmentTags.VILLAGER_BIOMES.contains(name) ? name : name(typeOf(biome));
    }

    /** Vanilla: snowy biomes 0 and below, taigas 0.2 to 0.3, plains 0.8, jungles 0.95, savannas and deserts 2. */
    static VillagerType byTemperature(float temperature) {
        if (temperature < 0.15F) {
            return VillagerType.SNOW;
        }
        if (temperature < 0.35F) {
            return VillagerType.TAIGA;
        }
        return temperature < 1 ? VillagerType.PLAINS : temperature < 1.5F ? VillagerType.SAVANNA : VillagerType.DESERT;
    }

    public static String name(VillagerType type) {
        return BuiltInRegistries.VILLAGER_TYPE.getKey(type).getPath();
    }

    private static TagKey<Biome> common(String name) {
        return tag(ResourceLocation.fromNamespaceAndPath("c", "is_" + name));
    }

    private static TagKey<Biome> tag(ResourceLocation id) {
        return TagKey.create(Registries.BIOME, id);
    }
}
