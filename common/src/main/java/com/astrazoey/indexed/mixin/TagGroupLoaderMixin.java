package com.astrazoey.indexed.mixin;

import net.minecraft.tags.TagManager;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.registries.Registries;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;

@Mixin(TagLoader.class)
public class TagGroupLoaderMixin {
    @Shadow @Final private String directory;

    @ModifyReturnValue(method="load", at = @At(value="TAIL"))
    public Map<ResourceLocation, List<TagLoader.EntryWithSource>> loadTags(Map<ResourceLocation, List<TagLoader.EntryWithSource>> original) {
        // Without the villager nerfs, books don't list the biomes that sell them
        if (this.directory.equals(TagManager.getTagDir(Registries.ENCHANTMENT)) && !CommonClass.getConfig().isEnableVillagerNerfs()) {
            IndexedEnchantmentTags.VILLAGER_BIOMES.forEach(biome -> original.remove(IndexedEnchantmentTags.biomeTrades(biome).location()));
        }
        return original;
    }
}
