package com.astrazoey.indexed.mixin;

import net.minecraft.tags.FluidTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;



@Mixin(Player.class)
public class PlayerEntityMixin {

    @ModifyConstant(method="getExperienceReward", constant = @Constant(intValue = 100, ordinal = -1))
    public int removeDeathXpCap(int oldCap) {
        return 10000;
    }



    /** Aqua Affinity II and higher mine faster than on land, as in newer versions. */
    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float indexed$aquaAffinity(float speed) {
        Player player = (Player) (Object) this;
        int level = EnchantmentHelper.getEnchantmentLevel(Enchantments.AQUA_AFFINITY, player);
        return level > 1 && player.isEyeInFluid(FluidTags.WATER) ? speed * 0.2F * (1 + 4 * level) : speed;
    }
}
