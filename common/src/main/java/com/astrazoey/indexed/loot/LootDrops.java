package com.astrazoey.indexed.loot;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.List;

/** Changes what a loot table (also a nested one) just generated. Fabric has no event for this in 1.21.1, see LootDropsMixin. */
@FunctionalInterface
public interface LootDrops {
    List<LootDrops> LISTENERS = new ArrayList<>();

    void modify(ResourceKey<LootTable> table, LootContext context, List<ItemStack> drops);
}
