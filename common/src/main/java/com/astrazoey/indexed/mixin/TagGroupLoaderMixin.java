package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Constants;
import com.astrazoey.indexed.compat.DungeonsAndTaverns;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagLoader;

@Mixin(TagLoader.class)
public class TagGroupLoaderMixin {
    @Shadow @Final private String directory;

    @ModifyReturnValue(method="load", at = @At(value="TAIL"))
    public Map<Identifier, List<TagLoader.EntryWithSource>> loadTags(Map<Identifier, List<TagLoader.EntryWithSource>> original) {
        List<TagLoader.EntryWithSource> entriesToRemove = new ArrayList<>();
        for (var resource : original.entrySet()) {
            if (resource.getKey().toLanguageKey().equals("minecraft.tradeable")) {
                for (TagLoader.EntryWithSource entry : resource.getValue())
                {
                    String entryName = entry.entry().toString();
                    if (entryName.equals("#minecraft:non_treasure")) {
                        if (CommonClass.getConfig().isEnableVillagerNerfs()) {
                            entriesToRemove.add(entry);
                        }
                    }
                }
            }
            for (TagLoader.EntryWithSource removable : entriesToRemove) {
                resource.getValue().remove(removable);
            }
        }

        // Librarian books: Indexed's biome trades replace vanilla's (other mods' trades stay)
        boolean villagerNerfs = CommonClass.getConfig().isEnableVillagerNerfs();
        if (this.directory.equals(Registries.tagsDirPath(Registries.VILLAGER_TRADE)) && villagerNerfs) {
            original.forEach((tag, entries) -> {
                if (tag.getNamespace().equals("minecraft") && tag.getPath().startsWith("librarian/")) {
                    entries.removeIf(entry -> entry.entry().toString().matches("minecraft:librarian/.*enchanted_book"));
                    String trade = switch (tag.getPath()) {
                        case "librarian/level_2" -> "librarian/2/biome_book";
                        case "librarian/level_4" -> "librarian/4/random_book";
                        case "librarian/level_5" -> "librarian/5/biome_book";
                        default -> null;
                    };
                    if (trade != null) {
                        entries.add(new TagLoader.EntryWithSource(TagEntry.element(CommonClass.id(trade)), Constants.MOD_NAME));
                    }
                }
            });
        }
        // Without them, books don't list the biomes that sell them
        if (this.directory.equals(Registries.tagsDirPath(Registries.ENCHANTMENT)) && !villagerNerfs) {
            IndexedEnchantmentTags.VILLAGER_BIOMES.forEach(biome -> original.remove(IndexedEnchantmentTags.biomeTrades(biome).location()));
        }

        // Dungeons and Taverns compat: Wax Wings counts as a curse (red name, raises the cap, kept by globe/grindstone).
        // Optional entry, so it's ignored when D&T isn't installed.
        if (this.directory.equals(Registries.tagsDirPath(Registries.ENCHANTMENT)) && CommonClass.getConfig().isEnableDntCompat()) {
            List<TagLoader.EntryWithSource> curses = original.get(EnchantmentTags.CURSE.location());
            if (curses != null) {
                curses.add(new TagLoader.EntryWithSource(TagEntry.optionalElement(DungeonsAndTaverns.WAX_WINGS.identifier()), Constants.MOD_NAME + " (Dungeons and Taverns compat)"));
            }
        }
        return original;
    }
}
