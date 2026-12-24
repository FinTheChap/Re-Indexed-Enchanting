package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.CommonClass;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Books sold by other trades than {@link com.astrazoey.indexed.VillagerBooks} are capped at level II when villager nerfs are enabled. */
@Mixin(targets = "net.minecraft.world.entity.npc.villager.VillagerTrades$EnchantBookForEmeralds")
public class EnchantBookFactoryMixin {

    @Redirect(method = "getOffer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"))
    private int indexed$capVillagerBookLevel(Enchantment enchantment) {
        int maxLevel = enchantment.getMaxLevel();
        if (maxLevel > 2 && CommonClass.getConfig().isEnableVillagerNerfs()) {
            return 2;
        }
        return maxLevel;
    }
}
