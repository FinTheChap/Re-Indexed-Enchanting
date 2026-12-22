package com.astrazoey.indexed.mixin;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;
import java.util.Map;

/**
 * Accessor for {@link Enchantment.Builder}, used by the enchantment modifications
 * (max level, exclusivity, rarity and effect nerfs). Replaces the old dependency on
 * Fabric API's internal {@code net.fabricmc.fabric.mixin.item.EnchantmentBuilderAccessor}.
 */
@Mixin(Enchantment.Builder.class)
public interface EnchantmentBuilderAccessor {

    @Accessor("definition")
    Enchantment.EnchantmentDefinition indexed$getDefinition();

    @Mutable
    @Accessor("definition")
    void indexed$setDefinition(Enchantment.EnchantmentDefinition definition);

    @Accessor("exclusiveSet")
    HolderSet<Enchantment> indexed$getExclusiveSet();

    @Accessor("effectLists")
    Map<DataComponentType<?>, List<?>> indexed$getEffectLists();

    @Mutable
    @Accessor("effectLists")
    void indexed$setEffectLists(Map<DataComponentType<?>, List<?>> effectLists);

    @Accessor("effectMapBuilder")
    DataComponentMap.Builder indexed$getEffectMap();

    @Mutable
    @Accessor("effectMapBuilder")
    void indexed$setEffectMap(DataComponentMap.Builder effectMap);

    @Invoker("getEffectsList")
    <E> List<E> indexed$invokeGetEffectsList(DataComponentType<List<E>> type);
}
