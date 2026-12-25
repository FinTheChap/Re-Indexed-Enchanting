package com.finthechap.reindexed;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.block.Biome;
import org.bukkit.entity.Villager;

import java.util.List;

/** Which of the seven villager types fits a biome, also for biomes from datapacks such as Terralith. */
final class Biomes {
    private static final List<String> TYPES = List.of("snow", "jungle", "swamp", "desert", "savanna", "taiga", "plains");

    private Biomes() {
    }

    /** "sea" for oceans, beaches and rivers, otherwise a villager type. */
    static String fishing(Location at) {
        Biome biome = at.getBlock().getBiome();
        return in(biome, "minecraft:is_ocean") || in(biome, "minecraft:is_beach") || in(biome, "minecraft:is_river") ? "sea" : type(at);
    }

    /** Minecraft calls villagers of all biomes it doesn't know plains villagers. */
    static String of(Villager villager) {
        String type = villager.getVillagerType().getKey().value();
        boolean unknown = type.equals("plains") && !key(villager.getLocation().getBlock().getBiome()).namespace().equals("minecraft");
        return unknown || !TYPES.contains(type) ? type(villager.getLocation()) : type;
    }

    private static String type(Location at) {
        Biome biome = at.getBlock().getBiome();
        for (String type : TYPES) {
            if (in(biome, "indexed:villager_type/" + type)) {
                return type;
            }
        }
        return key(biome).namespace().equals("minecraft") ? "plains" : byTemperature(at.getBlock().getTemperature());
    }

    static String byTemperature(double temperature) {
        return temperature < 0.15 ? "snow" : temperature < 0.35 ? "taiga" : temperature < 1 ? "plains" : temperature < 1.5 ? "savanna" : "desert";
    }

    private static NamespacedKey key(Biome biome) {
        return biomes().getKeyOrThrow(biome);
    }

    private static Registry<Biome> biomes() {
        return RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME);
    }

    private static boolean in(Biome biome, String tag) {
        TagKey<Biome> key = TagKey.create(RegistryKey.BIOME, Key.key(tag));
        return biomes().hasTag(key) && biomes().getTag(key).contains(TypedKey.create(RegistryKey.BIOME, key(biome)));
    }
}
