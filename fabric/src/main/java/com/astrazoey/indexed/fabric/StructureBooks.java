package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Enchants;
import com.astrazoey.indexed.loot.LootDrops;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.entries.LootItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Enchanted books found in structures: half (configurable) have one of the structure's own enchantments
 * (tags indexed:structure_books/...), half a random one; 65% and 35% in Trail Ruins.
 */
public final class StructureBooks {

    static final Map<ResourceLocation, String> THEMES = new HashMap<>();

    private static final float TRAIL_RUINS_THEMED_CHANCE = 0.65F;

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
        theme("ruined_portal", BuiltInLootTables.RUINED_PORTAL);
        theme("end_city", BuiltInLootTables.END_CITY_TREASURE);
        theme("swamp_hut", CommonClass.SWAMP_HUT_CHEST);
        theme("trail_ruins", BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_RARE);
    }

    private StructureBooks() {
    }

    private static void theme(String theme, ResourceLocation... tables) {
        for (ResourceLocation table : tables) {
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
        LootTableEvents.MODIFY.register((resourceManager, lootManager, key, table, source) -> {
            if (MechanicSettings.get().structure_books && BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_RARE.equals(key)) {
                table.modifyPools(pool -> pool.add(LootItem.lootTableItem(Items.ENCHANTED_BOOK))); // enchanted below
            }
        });
        LootDrops.LISTENERS.add((table, context, drops) -> {
            String theme = THEMES.get(table);
            if (theme != null) {
                drops.stream().filter(stack -> stack.is(Items.ENCHANTED_BOOK)).forEach(book -> reroll(book, theme, context.getRandom()));
            }
        });
    }

    private static void reroll(ItemStack book, String theme, RandomSource random) {
        Map<Enchantment, Integer> current = EnchantmentHelper.getEnchantments(book);
        if (!MechanicSettings.get().structure_books && !current.isEmpty()) {
            return; // Trail Ruins books are still blank until the next /reload
        }
        if (current.keySet().stream().anyMatch(IndexedEnchantmentTags::isLootOnly)) {
            return; // placed there by another datapack itself
        }
        if (random.nextFloat() < themedChance(theme)) {
            set(book, Enchants.in(tag(theme)), random);
        } else if (current.size() <= 1) { // vanilla's random books with several enchantments stay
            set(book, Enchants.onRandomLoot().stream().filter(e -> !IndexedEnchantmentTags.isLootOnly(e)).toList(), random);
        }
    }

    private static void set(ItemStack book, List<Enchantment> options, RandomSource random) {
        if (options.isEmpty()) {
            return;
        }
        Enchantment enchantment = options.get(random.nextInt(options.size()));
        Enchants.set(book, new HashMap<>(Map.of(enchantment, Mth.nextInt(random, enchantment.getMinLevel(), enchantment.getMaxLevel()))));
    }
}
