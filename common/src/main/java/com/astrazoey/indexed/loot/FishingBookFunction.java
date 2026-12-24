package com.astrazoey.indexed.loot;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Fishing;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * A fished enchanted book: half have an enchantment of the biome (its librarian list, or tag
 * indexed:structure_books/fishing at sea), half a random one. Bait power raises the level, up to {@code maxLevel}.
 */
public record FishingBookFunction(int maxLevel) implements LootItemFunction {

    public static final MapCodec<FishingBookFunction> CODEC = Codec.INT.fieldOf("max_level").xmap(FishingBookFunction::new, FishingBookFunction::maxLevel);

    private static final float BIOME_CHANCE = 0.5F;

    private static final LootItemFunctionType<FishingBookFunction> TYPE = new LootItemFunctionType<>(CODEC);

    public static void init() {
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, CommonClass.id("fishing_book"), TYPE);
    }

    @Override
    public LootItemFunctionType<FishingBookFunction> getType() {
        return TYPE;
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        RandomSource random = context.getRandom();
        var origin = context.getOptionalParameter(LootContextParams.ORIGIN);
        boolean fromBiome = origin != null && random.nextFloat() < BIOME_CHANCE;
        String biome = fromBiome ? Fishing.biome(context.getLevel().getBiome(BlockPos.containing(origin))) : "";
        List<Holder<Enchantment>> pool = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .get(fromBiome ? IndexedEnchantmentTags.fishing(biome) : EnchantmentTags.ON_RANDOM_LOOT)
                .map(set -> set.stream().filter(enchantment -> !IndexedEnchantmentTags.isLootOnly(enchantment)).toList()).orElse(List.of());
        if (pool.isEmpty()) {
            return ItemStack.EMPTY;
        }
        float power = context.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof FishingHook hook ? Fishing.power(hook) : 0;
        Holder<Enchantment> enchantment = pool.get(random.nextInt(pool.size()));
        int level = Mth.nextInt(random, Fishing.minBookLevel(power), Fishing.maxBookLevel(power));
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(enchantment, Math.min(level, Math.min(maxLevel, enchantment.value().getMaxLevel())));
        return book;
    }
}
