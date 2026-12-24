package com.astrazoey.indexed.registry;

import com.astrazoey.indexed.CommonClass;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import org.apache.commons.lang3.mutable.MutableFloat;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Custom enchantment effect component types used by Indexed's enchantments
 * (e.g. Infinity's replenish chance and Forgery's repair cost reduction).
 * Must be registered before datapacks load, since forgery.json references them.
 */
public class IndexedEnchantmentComponents {

    public static final DataComponentType<List<ConditionalEffect<EnchantmentValueEffect>>> REPLENISH_PROJECTILE = register("replenish_projectile", builder ->
            builder.persistent(ConditionalEffect.codec(EnchantmentValueEffect.CODEC, LootContextParamSets.ENCHANTED_ITEM).listOf()));

    // Registered for parity with 26.2; no enchantment currently uses it.
    public static final DataComponentType<List<ConditionalEffect<EnchantmentValueEffect>>> ESSENCE = register("essence", builder ->
            builder.persistent(ConditionalEffect.codec(EnchantmentValueEffect.CODEC, LootContextParamSets.ENCHANTED_ITEM).listOf()));

    public static final DataComponentType<EnchantmentValueEffect> REDUCE_REPAIR_COST = register("reduce_repair_cost", builder ->
            builder.persistent(EnchantmentValueEffect.CODEC));

    /** Forces class loading (and therefore registration) at a well-defined point. */
    public static void init() {
    }

    /** Sums an unconditional list-type value effect over every enchantment on the stack. */
    public static int getListValue(DataComponentType<List<ConditionalEffect<EnchantmentValueEffect>>> type, RandomSource random, ItemStack stack) {
        MutableFloat value = new MutableFloat(0);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getEnchantments().entrySet()) {
            for (ConditionalEffect<EnchantmentValueEffect> effect : entry.getKey().value().getEffects(type)) {
                value.setValue(effect.effect().process(entry.getIntValue(), random, value.floatValue()));
            }
        }
        return value.intValue();
    }

    /** Sums a single-value effect over every enchantment on the stack. */
    public static int getValue(DataComponentType<EnchantmentValueEffect> type, RandomSource random, ItemStack stack) {
        MutableFloat value = new MutableFloat(0);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getEnchantments().entrySet()) {
            entry.getKey().value().modifyUnfilteredValue(type, random, entry.getIntValue(), value);
        }
        return value.intValue();
    }

    private static <T> DataComponentType<T> register(String id, UnaryOperator<DataComponentType.Builder<T>> builderOperator) {
        return Registry.register(BuiltInRegistries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, CommonClass.id(id), builderOperator.apply(DataComponentType.builder()).build());
    }
}
