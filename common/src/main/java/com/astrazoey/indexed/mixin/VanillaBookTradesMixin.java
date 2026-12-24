package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.VillagerBooks;
import org.spongepowered.asm.mixin.Mixin;

/** Marks the trades a librarian's vanilla books come from. TypeSpecificTrade is used by the villager trade experiment. */
@Mixin(targets = {"net.minecraft.world.entity.npc.villager.VillagerTrades$EnchantBookForEmeralds", "net.minecraft.world.entity.npc.villager.VillagerTrades$TypeSpecificTrade"})
public class VanillaBookTradesMixin implements VillagerBooks.Vanilla {
}
