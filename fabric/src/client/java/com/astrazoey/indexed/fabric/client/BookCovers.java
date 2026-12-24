package com.astrazoey.indexed.fabric.client;

import com.astrazoey.indexed.CommonClass;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.List;

/** The {@code indexed:cover} item property: which model override of the book cover pack an enchanted book uses. */
final class BookCovers {

    /** First match wins. The position (from 1) / 100 is the predicate in the pack's models/item/enchanted_book.json,
     * so covers of enchantments that 1.20.1 doesn't have keep their place. */
    private static final List<String> ORDER = List.of(
            "minecraft:wind_burst", "minecraft:vanishing_curse", "minecraft:breach", "minecraft:density", "minecraft:fortune",
            "minecraft:silk_touch", "minecraft:efficiency", "minecraft:infinity", "minecraft:smite", "minecraft:fire_aspect",
            "minecraft:aqua_affinity", "minecraft:sharpness", "minecraft:knockback", "minecraft:channeling", "minecraft:flame", "minecraft:punch",
            "minecraft:power", "minecraft:riptide", "minecraft:loyalty", "minecraft:impaling", "minecraft:looting", "minecraft:sweeping",
            "minecraft:binding_curse", "minecraft:respiration", "minecraft:mending", "minecraft:frost_walker", "minecraft:depth_strider",
            "minecraft:thorns", "minecraft:swift_sneak", "minecraft:fire_protection", "minecraft:blast_protection", "minecraft:soul_speed",
            "minecraft:feather_falling", "minecraft:projectile_protection", "minecraft:protection", "minecraft:bane_of_arthropods",
            "minecraft:multishot", "minecraft:piercing", "minecraft:quick_charge", "minecraft:lure", "minecraft:luck_of_the_sea",
            "minecraft:unbreaking", "nova_structures:antidote", "nova_structures:conductivity_curse", "nova_structures:ghasted",
            "nova_structures:gravity", "nova_structures:illagers_bane", "nova_structures:multishot", "nova_structures:outreach",
            "nova_structures:photosynthesis", "nova_structures:piercing", "nova_structures:power", "nova_structures:traveler",
            "nova_structures:wax_wings", "nova_structures:wither_coated", "indexed:forgery");

    private BookCovers() {
    }

    static void register() {
        ItemProperties.register(Items.ENCHANTED_BOOK, CommonClass.id("cover"), (stack, level, entity, seed) -> cover(stack));
    }

    private static float cover(ItemStack stack) {
        int best = ORDER.size();
        for (var enchantment : EnchantmentHelper.getEnchantments(stack).keySet()) {
            int index = ORDER.indexOf(String.valueOf(BuiltInRegistries.ENCHANTMENT.getKey(enchantment)));
            if (index >= 0) best = Math.min(best, index);
        }
        return best == ORDER.size() ? 0 : (best + 1) / 100F;
    }
}
