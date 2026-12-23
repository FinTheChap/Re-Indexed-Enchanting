package com.astrazoey.indexed.registry;

import com.astrazoey.indexed.CommonClass;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Unit;

public final class IndexedDataComponents {

    /** Marks books enchanted from a plain book at the table: they can't be levelled up or copied from chiseled shelves. */
    public static final DataComponentType<Unit> TABLE_BOOK = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CommonClass.id("table_book"),
            DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC).build());

    /** Marks items with enchantments from the table: the grindstone returns less XP for them, so enchanting and grinding never pays off. */
    public static final DataComponentType<Unit> TABLE_ENCHANTED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CommonClass.id("table_enchanted"),
            DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC).build());

    private IndexedDataComponents() {
    }

    public static void init() {
    }
}
