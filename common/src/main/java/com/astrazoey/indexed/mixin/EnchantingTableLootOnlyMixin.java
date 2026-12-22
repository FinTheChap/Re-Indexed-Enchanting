package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.minecraft.core.Holder;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.stream.Stream;

/**
 * Enchanting table rolls (books, gear and Gilded Books, and so the Enchanted boost that re-levels them) never pick an
 * {@code indexed:loot_only} enchantment, even if a datapack puts one in {@code #minecraft:in_enchanting_table}.
 * Only the table's own pool is filtered: enchant_with_levels loot (e.g. D&T's) still uses its own options.
 */
@Mixin(EnchantmentMenu.class)
public class EnchantingTableLootOnlyMixin {

    @ModifyArg(method = "getEnchantmentList(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/ItemStack;II)Ljava/util/List;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;selectEnchantment(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/item/ItemStack;ILjava/util/stream/Stream;)Ljava/util/List;"),
            index = 3)
    private Stream<Holder<Enchantment>> indexed$excludeLootOnly(Stream<Holder<Enchantment>> pool) {
        return pool.filter(enchantment -> !IndexedEnchantmentTags.isLootOnly(enchantment));
    }
}
