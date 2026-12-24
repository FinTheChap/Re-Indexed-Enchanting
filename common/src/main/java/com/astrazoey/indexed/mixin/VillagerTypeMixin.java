package com.astrazoey.indexed.mixin;

import net.minecraft.core.Holder;
import com.astrazoey.indexed.BiomeVillagers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.VillagerType;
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
    private static Map<ResourceKey<Biome>, VillagerType> BY_BIOME;

    @Inject(method = "byBiome", at = @At("HEAD"), cancellable = true)
    private static void indexed$moddedBiomes(Holder<Biome> biome, CallbackInfoReturnable<VillagerType> cir) {
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        if (key != null && !key.location().getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && !BY_BIOME.containsKey(key)) {
            cir.setReturnValue(BiomeVillagers.typeOf(biome));
        }
    }
}
