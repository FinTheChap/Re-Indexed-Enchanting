package com.astrazoey.indexed.loot;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Enchants;
import com.astrazoey.indexed.Fishing;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * A fished enchanted book: half have an enchantment of the biome (its librarian list, or tag
 * indexed:structure_books/fishing at sea), half a random one. Bait power raises the level, up to {@code maxLevel}.
 * With {@code booksOnly} other items than enchanted books stay as they are.
 */
public record FishingBookFunction(int maxLevel, boolean booksOnly) implements LootItemFunction {
    private static final float BIOME_CHANCE = 0.5F;
    private static final LootItemFunctionType TYPE = new LootItemFunctionType(new Serializer<FishingBookFunction>() {
        @Override
        public void serialize(JsonObject json, FishingBookFunction function, JsonSerializationContext context) {
            json.addProperty("max_level", function.maxLevel);
            json.addProperty("books_only", function.booksOnly);
        }

        @Override
        public FishingBookFunction deserialize(JsonObject json, JsonDeserializationContext context) {
            return new FishingBookFunction(GsonHelper.getAsInt(json, "max_level"), GsonHelper.getAsBoolean(json, "books_only", false));
        }
    });

    public static void init() {
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, CommonClass.id("fishing_book"), TYPE);
    }

    @Override
    public LootItemFunctionType getType() {
        return TYPE;
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        if (booksOnly && !stack.is(Items.ENCHANTED_BOOK)) {
            return stack;
        }
        RandomSource random = context.getRandom();
        var origin = context.getParamOrNull(LootContextParams.ORIGIN);
        boolean fromBiome = origin != null && random.nextFloat() < BIOME_CHANCE;
        List<Enchantment> pool = (fromBiome
                ? Enchants.in(IndexedEnchantmentTags.fishing(Fishing.biome(context.getLevel().getBiome(BlockPos.containing(origin)))))
                : Enchants.onRandomLoot()).stream().filter(enchantment -> !IndexedEnchantmentTags.isLootOnly(enchantment)).toList();
        if (pool.isEmpty()) {
            return ItemStack.EMPTY;
        }
        float power = context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof FishingHook hook ? Fishing.power(hook) : 0;
        Enchantment enchantment = pool.get(random.nextInt(pool.size()));
        int level = Mth.nextInt(random, Fishing.minBookLevel(power), Fishing.maxBookLevel(power));
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        Enchants.add(book, enchantment, Math.min(level, Math.min(maxLevel, enchantment.getMaxLevel())));
        return book;
    }
}
