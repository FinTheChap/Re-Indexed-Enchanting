package com.astrazoey.indexed.loot;

import net.minecraft.world.level.storage.loot.ValidationContext;
import com.astrazoey.indexed.BiomeVillagers;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Turns a villager trade's result into an enchanted book.
 *
 * @param options            enchantments to pick from; without it, the ones sold in the villager's biome
 * @param avoidNearbyMasters prefer books that no other master librarian nearby sells as their final book
 */
public record VillagerBookFunction(Optional<HolderSet<Enchantment>> options, int minLevel, int maxLevel, boolean avoidNearbyMasters) implements LootItemFunction {

    public static final MapCodec<VillagerBookFunction> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RegistryCodecs.holderSet(Registries.ENCHANTMENT).optionalFieldOf("options").forGetter(VillagerBookFunction::options),
            Codec.INT.fieldOf("min_level").forGetter(VillagerBookFunction::minLevel),
            Codec.INT.fieldOf("max_level").forGetter(VillagerBookFunction::maxLevel),
            Codec.BOOL.optionalFieldOf("avoid_nearby_masters", false).forGetter(VillagerBookFunction::avoidNearbyMasters)
    ).apply(i, VillagerBookFunction::new));

    private static final double MASTER_RANGE = 48;
    private static final int MASTER_LEVEL = 5;

    public static void init() {
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, CommonClass.id("villager_book"), CODEC);
    }

    @Override
    public void validate(ValidationContext context) {
        // nothing to check
    }

    @Override
    public MapCodec<VillagerBookFunction> codec() {
        return CODEC;
    }

    /** An empty result makes the villager skip this trade. */
    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        if (!(context.getOptional(LootContextParams.THIS_ENTITY) instanceof Villager villager)) {
            return ItemStack.EMPTY;
        }
        List<Holder<Enchantment>> pool = new ArrayList<>(options.or(() -> biomeBooks(villager)).map(set -> set.stream().filter(e -> !IndexedEnchantmentTags.isLootOnly(e)).toList()).orElse(List.of()));
        if (avoidNearbyMasters) {
            Set<Holder<Enchantment>> taken = nearbyMasterBooks(villager);
            if (!taken.containsAll(pool)) {
                pool.removeAll(taken);
            }
        }
        if (pool.isEmpty()) {
            return ItemStack.EMPTY;
        }
        RandomSource random = context.getRandom();
        Holder<Enchantment> enchantment = pool.get(random.nextInt(pool.size()));
        int level = Math.min(Mth.nextInt(random, minLevel, maxLevel), enchantment.value().getMaxLevel());
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(enchantment, level);
        // Same price as vanilla's enchanted book trades
        book.set(DataComponents.ADDITIONAL_TRADE_COST, 2 + random.nextInt(5 + level * 10) + 3 * level);
        return book;
    }

    private static Optional<HolderSet<Enchantment>> biomeBooks(Villager villager) {
        var enchantments = villager.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        return villager.getVillagerData().type().unwrapKey()
                .flatMap(type -> enchantments.get(IndexedEnchantmentTags.biomeTrades(type.identifier().getPath())))
                // Types added by other mods have no list
                .or(() -> enchantments.get(IndexedEnchantmentTags.biomeTrades(
                        BiomeVillagers.typeOf(villager.level().getBiome(villager.blockPosition())).identifier().getPath())))
                .map(set -> set);
    }

    private static Set<Holder<Enchantment>> nearbyMasterBooks(Villager villager) {
        Set<Holder<Enchantment>> books = new HashSet<>();
        for (Villager other : villager.level().getEntitiesOfClass(Villager.class, villager.getBoundingBox().inflate(MASTER_RANGE),
                v -> v != villager && v.distanceTo(villager) <= MASTER_RANGE && v.getVillagerData().level() >= MASTER_LEVEL
                        && v.getVillagerData().profession().is(VillagerProfession.LIBRARIAN))) {
            for (MerchantOffer offer : other.getOffers().reversed()) {
                if (offer.getResult().is(Items.ENCHANTED_BOOK)) {
                    books.addAll(EnchantmentHelper.getEnchantmentsForCrafting(offer.getResult()).keySet());
                    break;
                }
            }
        }
        return books;
    }
}
