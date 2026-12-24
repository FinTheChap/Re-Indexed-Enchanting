package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.EnchantingType;
import com.astrazoey.indexed.MaxEnchantingSlots;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Grants the max_gold and max_knockback advancements when hitting with such an item
@Mixin(ItemStack.class)
public class ItemStackMixin {

    @Inject(method = "hurtEnemy", at = @At(value = "HEAD"))
    private void indexed$checkItemUse(LivingEntity target, Player attacker, CallbackInfoReturnable<Boolean> cir) {
        if (attacker instanceof ServerPlayer player) {
            indexed$grantAdvancementOnUse((ItemStack) (Object) this, player);
        }
    }

    @Unique
    private static void indexed$grantAdvancementOnUse(ItemStack stack, ServerPlayer user) {
        EnchantingType enchantingType = MaxEnchantingSlots.getEnchantType(stack);

        if (enchantingType != null && stack.is(Items.GOLDEN_SWORD)) {
            if (MaxEnchantingSlots.getCurrent(stack) >= enchantingType.getMaxEnchantingSlots()) {
                CommonClass.MAX_GOLD.trigger(user);
            }
        }

        if (EnchantmentHelper.getItemEnchantmentLevel(user.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.KNOCKBACK), stack) >= 5) {
            CommonClass.MAX_KNOCKBACK.trigger(user);
        }
    }
}
