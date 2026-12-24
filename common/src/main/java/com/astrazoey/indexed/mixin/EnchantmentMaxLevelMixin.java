package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantmentChanges;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.enchantment.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Every vanilla class that has its own max level, see EnchantmentChanges. */
@Mixin({Enchantment.class, ArrowDamageEnchantment.class, ArrowKnockbackEnchantment.class, ArrowPiercingEnchantment.class,
        DigDurabilityEnchantment.class, FireAspectEnchantment.class, FishingSpeedEnchantment.class, FrostWalkerEnchantment.class,
        KnockbackEnchantment.class, LootBonusEnchantment.class, OxygenEnchantment.class, ProtectionEnchantment.class,
        QuickChargeEnchantment.class, SoulSpeedEnchantment.class, SweepingEdgeEnchantment.class, SwiftSneakEnchantment.class,
        ThornsEnchantment.class, TridentImpalerEnchantment.class, TridentLoyaltyEnchantment.class, TridentRiptideEnchantment.class,
        WaterWalkerEnchantment.class})
public class EnchantmentMaxLevelMixin {
    @ModifyReturnValue(method = "getMaxLevel", at = @At("RETURN"))
    private int indexed$maxLevel(int vanilla) {
        return EnchantmentChanges.maxLevel((Enchantment) (Object) this, vanilla);
    }
}
