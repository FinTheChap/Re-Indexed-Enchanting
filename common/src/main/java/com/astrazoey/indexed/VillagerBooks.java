package com.astrazoey.indexed;

import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A villager's enchanted book trade. Trades are code in 1.21.11, data files since 26.1.
 *
 * @param options            enchantments to pick from; null for the ones sold in the villager's biome
 * @param avoidNearbyMasters prefer books that no other master librarian nearby sells as their final book
 */
public record VillagerBooks(TagKey<Enchantment> options, int minLevel, int maxLevel, boolean avoidNearbyMasters, int villagerXp) implements VillagerTrades.ItemListing {

    /** Vanilla's own book trades, see VanillaBookTradesMixin. */
    public interface Vanilla {
    }

    private static final double MASTER_RANGE = 48;
    private static final int MASTER_LEVEL = 5;
    private static final int MAX_USES = 3;

    /** Librarians sell Indexed's biome books instead of vanilla's (other mods' trades stay), master fishermen sell fishing books. */
    public static VillagerTrades.ItemListing[] change(VillagerData villager, VillagerTrades.ItemListing[] vanilla) {
        List<VillagerTrades.ItemListing> trades = new ArrayList<>(Arrays.asList(vanilla));
        if (villager.profession().is(VillagerProfession.FISHERMAN) && villager.level() == 5) {
            trades.add(new VillagerBooks(tag("fisherman"), 2, 3, false, 30));
        } else if (villager.profession().is(VillagerProfession.LIBRARIAN) && CommonClass.getConfig().isEnableVillagerNerfs()) {
            trades.removeIf(trade -> trade instanceof Vanilla);
            switch (villager.level()) {
                case 2 -> trades.add(new VillagerBooks(null, 1, 1, false, 5));
                case 4 -> trades.add(new VillagerBooks(tag("random"), 1, 2, false, 15));
                case 5 -> trades.add(new VillagerBooks(null, 2, 3, true, 30));
                default -> { }
            }
        }
        return trades.toArray(VillagerTrades.ItemListing[]::new);
    }

    private static TagKey<Enchantment> tag(String name) {
        return TagKey.create(Registries.ENCHANTMENT, CommonClass.id("trades/" + name));
    }

    /** No offer makes the villager pick another trade. */
    @Override
    public MerchantOffer getOffer(ServerLevel level, Entity entity, RandomSource random) {
        if (!(entity instanceof Villager villager)) {
            return null;
        }
        Optional<HolderSet.Named<Enchantment>> books = options == null ? biomeBooks(villager)
                : level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(options);
        List<Holder<Enchantment>> pool = new ArrayList<>(books.map(set -> set.stream().filter(e -> !IndexedEnchantmentTags.isLootOnly(e)).toList()).orElse(List.of()));
        if (avoidNearbyMasters) {
            Set<Holder<Enchantment>> taken = nearbyMasterBooks(villager);
            if (!taken.containsAll(pool)) {
                pool.removeAll(taken);
            }
        }
        if (pool.isEmpty()) {
            return null;
        }
        Holder<Enchantment> enchantment = pool.get(random.nextInt(pool.size()));
        int bookLevel = Math.min(Mth.nextInt(random, minLevel, maxLevel), enchantment.value().getMaxLevel());
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(enchantment, bookLevel);
        // Same price as vanilla's enchanted book trades
        int price = 2 + random.nextInt(5 + bookLevel * 10) + 3 * bookLevel;
        if (enchantment.is(EnchantmentTags.DOUBLE_TRADE_PRICE)) {
            price *= 2;
        }
        return new MerchantOffer(new ItemCost(Items.EMERALD, Math.min(price, 64)), Optional.of(new ItemCost(Items.BOOK)), book, MAX_USES, villagerXp, 0.2F);
    }

    private static Optional<HolderSet.Named<Enchantment>> biomeBooks(Villager villager) {
        var enchantments = villager.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        return villager.getVillagerData().type().unwrapKey().map(ResourceKey::identifier)
                .flatMap(type -> enchantments.get(IndexedEnchantmentTags.biomeTrades(type.getPath())))
                // Types added by other mods have no list
                .or(() -> enchantments.get(IndexedEnchantmentTags.biomeTrades(
                        BiomeVillagers.typeOf(villager.level().getBiome(villager.blockPosition())).identifier().getPath())));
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
