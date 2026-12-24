package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.registry.IndexedItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// Treats gold-bound books like books when enchanting (enchant_with_levels loot, enchant command paths)
@Mixin(EnchantmentHelper.class)
public class GoldBoundBookEnchantmentMixin {

    @Redirect(method = "getAvailableEnchantmentResults(ILnet/minecraft/world/item/ItemStack;Ljava/util/stream/Stream;)Ljava/util/List;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean indexed$isGoldBoundBook(ItemStack itemStack, net.minecraft.world.item.Item item) {
        return itemStack.is(Items.BOOK) || itemStack.is(IndexedItems.GOLD_BOUND_BOOK);
    }

    @Redirect(method = "enchantItem(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/item/ItemStack;ILjava/util/stream/Stream;)Lnet/minecraft/world/item/ItemStack;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean indexed$isGoldBoundBookWhenEnchanting(ItemStack itemStack, net.minecraft.world.item.Item item) {
        return itemStack.is(Items.BOOK) || itemStack.is(IndexedItems.GOLD_BOUND_BOOK);
    }
}
