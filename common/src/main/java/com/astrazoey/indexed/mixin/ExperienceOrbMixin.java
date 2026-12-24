package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantmentChanges;
import com.astrazoey.indexed.Overcharge;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mending repairs more with each level. Overcharged items never get repairs: they are excluded when the orb picks
 * an item, so the XP goes to other damaged Mending items, or to the player as normal.
 */
@Mixin(ExperienceOrb.class)
public class ExperienceOrbMixin {
    @Inject(method = "repairPlayerItems", at = @At("HEAD"), cancellable = true)
    private void indexed$repair(Player player, int xp, CallbackInfoReturnable<Integer> cir) {
        while (xp > 0) {
            var entry = EnchantmentHelper.getRandomItemWith(Enchantments.MENDING, player, stack -> stack.isDamaged() && !Overcharge.isOvercharged(stack));
            if (entry == null) {
                break;
            }
            ItemStack stack = entry.getValue();
            int possible = EnchantmentChanges.mendingRepair(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MENDING, stack), xp);
            int repaired = Math.min(possible, stack.getDamageValue());
            stack.setDamageValue(stack.getDamageValue() - repaired);
            xp -= repaired * xp / possible;
        }
        cir.setReturnValue(xp);
    }
}
