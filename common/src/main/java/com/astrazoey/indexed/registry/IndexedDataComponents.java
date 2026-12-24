package com.astrazoey.indexed.registry;

import com.astrazoey.indexed.CommonClass;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;

public final class IndexedDataComponents {

    /** Marks books enchanted from a plain book at the table: they can't be levelled up or copied from chiseled shelves. */
    public static final DataComponentType<Unit> TABLE_BOOK = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CommonClass.id("table_book"),
            DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)).build());

    /**
     * On items with enchantments from the table: the levels paid for them, the most the grindstone returns.
     * The mark was first saved without a number; those items only get the usual tenth (see EnchantCosts).
     */
    public static final DataComponentType<Integer> TABLE_ENCHANTED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CommonClass.id("table_enchanted"),
            DataComponentType.<Integer>builder().persistent(Codec.withAlternative(Codec.INT, Unit.CODEC, unit -> 1000)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private IndexedDataComponents() {
    }

    public static void init() {
    }
}
