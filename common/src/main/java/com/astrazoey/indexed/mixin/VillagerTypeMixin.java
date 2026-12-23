package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.BiomeVillagers;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/** Villagers fit the biomes of world generation mods. Vanilla's biomes, and those a mod registered itself, stay as they are. */
@Mixin(VillagerType.class)
public class VillagerTypeMixin {

    @Shadow @Final
    private static Map<ResourceKey<Biome>, ResourceKey<VillagerType>> BY_BIOME;

    @Inject(method = "byBiome", at = @At("HEAD"), cancellable = true)
    private static void indexed$moddedBiomes(Holder<Biome> biome, CallbackInfoReturnable<ResourceKey<VillagerType>> cir) {
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        if (key != null && !key.identifier().getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && !BY_BIOME.containsKey(key)) {
            cir.setReturnValue(BiomeVillagers.typeOf(biome));
        }
    }
}
