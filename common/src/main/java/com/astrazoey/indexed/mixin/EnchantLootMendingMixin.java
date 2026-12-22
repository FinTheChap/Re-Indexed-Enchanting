package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.Overcharge;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Loot gear that ends up Overcharged after enchant_randomly / enchant_with_levels must not have Mending:
 * it is swapped for another valid enchantment at the same level. Runs after every such function,
 * so chained functions in Indexed's loot tables are covered too. Books are untouched.
 */
@Mixin({EnchantRandomlyFunction.class, EnchantWithLevelsFunction.class})
public class EnchantLootMendingMixin {
    @Inject(method = "run", at = @At("RETURN"))
    private void indexed$noMendingOnOvercharged(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack result = cir.getReturnValue();
        if (Overcharge.isOvercharged(result) && Overcharge.hasMending(result)) {
            // Loot-only enchantments (e.g. Dungeons and Taverns') never show up as a replacement in other loot
            List<Holder<Enchantment>> pool = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                    .<Holder<Enchantment>>map(h -> h)
                    .filter(h -> !IndexedEnchantmentTags.isLootOnly(h))
                    .toList();
            Overcharge.removeMendingIfOvercharged(result, pool, context.getRandom());
        }
    }
}
