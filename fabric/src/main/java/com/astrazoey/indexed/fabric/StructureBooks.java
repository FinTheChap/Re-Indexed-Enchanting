package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.loot.LootDrops;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Enchanted books found in structures: half (configurable) have one of the structure's own enchantments
 * (tags indexed:structure_books/...), half a random one; 65% and 35% in Trail Ruins. With Dungeons and Taverns, 1 in 4 of a structure's own
 * books is one of its D&T enchantments (tags indexed:structure_books/dnt/...).
 */
public final class StructureBooks {

    static final Map<ResourceKey<LootTable>, String> THEMES = new HashMap<>();

    private static final float TRAIL_RUINS_THEMED_CHANCE = 0.65F;
    private static final float DNT_CHANCE = 0.25F;

    static {
        theme("dungeon", BuiltInLootTables.SIMPLE_DUNGEON);
        theme("mineshaft", BuiltInLootTables.ABANDONED_MINESHAFT);
        theme("desert_pyramid", BuiltInLootTables.DESERT_PYRAMID);
        theme("jungle_temple", BuiltInLootTables.JUNGLE_TEMPLE);
        theme("buried_treasure", BuiltInLootTables.BURIED_TREASURE);
        theme("ocean_ruins", BuiltInLootTables.UNDERWATER_RUIN_BIG, BuiltInLootTables.UNDERWATER_RUIN_SMALL);
        theme("shipwreck", BuiltInLootTables.SHIPWRECK_TREASURE);
        theme("fortress", BuiltInLootTables.NETHER_BRIDGE);
        theme("bastion", BuiltInLootTables.BASTION_OTHER, BuiltInLootTables.BASTION_TREASURE, BuiltInLootTables.BASTION_BRIDGE, BuiltInLootTables.BASTION_HOGLIN_STABLE);
        theme("mansion", BuiltInLootTables.WOODLAND_MANSION);
        theme("outpost", BuiltInLootTables.PILLAGER_OUTPOST);
        theme("igloo", BuiltInLootTables.IGLOO_CHEST);
        theme("ancient_city", BuiltInLootTables.ANCIENT_CITY);
        theme("stronghold", BuiltInLootTables.STRONGHOLD_LIBRARY, BuiltInLootTables.STRONGHOLD_CORRIDOR, BuiltInLootTables.STRONGHOLD_CROSSING);
        theme("trial_chamber", BuiltInLootTables.TRIAL_CHAMBERS_REWARD_RARE, BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS_RARE);
        theme("ruined_portal", BuiltInLootTables.RUINED_PORTAL);
        theme("end_city", BuiltInLootTables.END_CITY_TREASURE);
        theme("swamp_hut", CommonClass.SWAMP_HUT_CHEST);
        theme("trail_ruins", BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_RARE);
    }

    private StructureBooks() {
    }

    @SafeVarargs
    private static void theme(String theme, ResourceKey<LootTable>... tables) {
        for (ResourceKey<LootTable> table : tables) {
            THEMES.put(table, theme);
        }
    }

    static TagKey<Enchantment> tag(String theme) {
        return TagKey.create(Registries.ENCHANTMENT, CommonClass.id("structure_books/" + theme));
    }

    static float themedChance(String theme) {
        return theme.equals("trail_ruins") ? TRAIL_RUINS_THEMED_CHANCE : MechanicSettings.get().structure_book_chance / 100F;
    }

    public static void register() {
        // Trail Ruins have no chests: a book joins the rare brushing finds, as likely as each of the others
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (MechanicSettings.get().structure_books && BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_RARE.equals(key)) {
                table.modifyPools(pool -> pool.add(LootItem.lootTableItem(Items.ENCHANTED_BOOK))); // enchanted below
            }
        });
        LootDrops.LISTENERS.add((table, context, drops) -> {
            String theme = THEMES.get(table);
            if (theme != null) {
                var enchantments = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                drops.stream().filter(stack -> stack.is(Items.ENCHANTED_BOOK)).forEach(book -> reroll(book, theme, enchantments, context.getRandom()));
            }
        });
    }

    private static void reroll(ItemStack book, String theme, HolderLookup.RegistryLookup<Enchantment> enchantments, RandomSource random) {
        ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(book);
        if (!MechanicSettings.get().structure_books && !current.isEmpty()) {
            return; // Trail Ruins books are still blank until the next /reload
        }
        if (current.keySet().stream().anyMatch(IndexedEnchantmentTags::isLootOnly)) {
            return; // placed there by Dungeons and Taverns itself
        }
        if (random.nextFloat() < themedChance(theme)) {
            List<Holder<Enchantment>> dnt = options(enchantments, tag("dnt/" + theme));
            set(book, !dnt.isEmpty() && random.nextFloat() < DNT_CHANCE ? dnt : options(enchantments, tag(theme)), random);
        } else if (current.size() <= 1) { // vanilla's random books with several enchantments stay
            set(book, options(enchantments, EnchantmentTags.ON_RANDOM_LOOT).stream().filter(e -> !IndexedEnchantmentTags.isLootOnly(e)).toList(), random);
        }
    }

    private static List<Holder<Enchantment>> options(HolderLookup.RegistryLookup<Enchantment> enchantments, TagKey<Enchantment> tag) {
        return enchantments.get(tag).map(set -> set.stream().toList()).orElse(List.of());
    }

    private static void set(ItemStack book, List<Holder<Enchantment>> options, RandomSource random) {
        if (options.isEmpty()) {
            return;
        }
        Holder<Enchantment> enchantment = options.get(random.nextInt(options.size()));
        book.set(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        book.enchant(enchantment, Mth.nextInt(random, enchantment.value().getMinLevel(), enchantment.value().getMaxLevel()));
    }
}
