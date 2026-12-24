package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.registry.IndexedItems;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;


@Mixin(EnchantmentMenu.class)
public class GoldBoundBookMixin {
    // turns the gold-bound book into an enchanted book when enchanting
    @Redirect(
            method = "method_17410",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z")
    )
    private boolean indexed$transmuteGoldBoundBook(ItemStack itemStack, net.minecraft.world.item.Item item) {
        return itemStack.is(Items.BOOK) || itemStack.is(IndexedItems.GOLD_BOUND_BOOK);
    }

}
