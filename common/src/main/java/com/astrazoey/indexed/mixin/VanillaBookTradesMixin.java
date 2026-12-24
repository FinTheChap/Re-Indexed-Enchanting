package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.VillagerBooks;
import org.spongepowered.asm.mixin.Mixin;

/** Marks the trades a librarian's vanilla books come from. */
@Mixin(targets = "net.minecraft.world.entity.npc.VillagerTrades$EnchantBookForEmeralds")
public class VanillaBookTradesMixin implements VillagerBooks.Vanilla {
}
