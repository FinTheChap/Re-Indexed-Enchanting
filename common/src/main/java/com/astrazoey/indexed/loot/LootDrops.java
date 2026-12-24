package com.astrazoey.indexed.loot;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Changes what a loot table (also a nested one) just generated. Fabric has no event for this in 1.20.1, see LootDropsMixin. */
@FunctionalInterface
public interface LootDrops {
    List<LootDrops> LISTENERS = new ArrayList<>();

    /** Ids of the loaded loot tables; a table doesn't know its own in 1.20.1. */
    Map<LootTable, ResourceLocation> IDS = Collections.synchronizedMap(new WeakHashMap<>());

    void modify(ResourceLocation table, LootContext context, List<ItemStack> drops);
}
