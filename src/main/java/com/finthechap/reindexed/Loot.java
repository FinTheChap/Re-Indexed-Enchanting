package com.finthechap.reindexed;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.keys.tags.EnchantmentTagKeys;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseLootEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootContext;
import org.bukkit.loot.LootTable;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Chests, barrels and vaults: extra gear by tier, more enchanted gear, and books that match the structure.
 * The item and enchantment lists are data (src/main/resources/datapack, from the mod by tools/make_data.py).
 */
final class Loot implements Listener {
    private static final Random RANDOM = new Random();
    private static final TagKey<Enchantment> CHEST_GEAR_WITH_DNT = TagKey.create(RegistryKey.ENCHANTMENT, Key.key("indexed", "chest_gear_with_dnt"));
    /** Chests that can hold Gilded Books and Vitalis. */
    private static final Set<String> SPECIAL = Set.of("end_city_treasure", "abandoned_mineshaft", "stronghold_library", "bastion_treasure", "woodland_mansion",
            "nether_bridge", "pillager_outpost", "simple_dungeon", "ruined_portal");
    private static final Set<String> GEAR = Set.of("sword", "axe", "pickaxe", "shovel", "hoe", "spear", "helmet", "chestplate", "leggings", "boots",
            "bow", "crossbow", "trident", "mace", "shield");
    /** The books of a chest: the list of enchantments (tag structure_books/...), and the table with extra books, if any. */
    private static final Map<String, Books> BOOKS = new HashMap<>();

    /** The Dungeons and Taverns chests and their tiers. */
    private static final Map<String, String> DNT_TIERS = new HashMap<>();

    private record Books(String theme, String extra) {
    }

    static {
        books("dungeon", "indexed_dungeon", "simple_dungeon");
        books("mineshaft", "indexed_mineshaft", "abandoned_mineshaft");
        books("desert_pyramid", "indexed_temple", "desert_pyramid");
        books("jungle_temple", "indexed_temple", "jungle_temple");
        books("buried_treasure", "indexed_buried_treasure", "buried_treasure");
        books("ocean_ruins", "indexed_water_ruin", "underwater_ruin_big", "underwater_ruin_small");
        books("shipwreck", "indexed_shipwreck", "shipwreck_treasure");
        books("fortress", "indexed_nether_bridge", "nether_bridge");
        books("bastion", "indexed_nether_bridge", "bastion_other");
        books("bastion", null, "bastion_treasure", "bastion_bridge", "bastion_hoglin_stable");
        books("mansion", "indexed_mansion", "woodland_mansion");
        books("outpost", "indexed_outpost", "pillager_outpost");
        books("igloo", "indexed_igloo", "igloo_chest");
        books("ancient_city", null, "ancient_city");
        books("stronghold", null, "stronghold_library", "stronghold_corridor", "stronghold_crossing");
        books("trial_chamber", null, "trial_chambers/reward", "trial_chambers/reward_ominous");
        books("ruined_portal", "indexed_structure_books", "ruined_portal");
        books("end_city", "indexed_structure_books", "end_city_treasure");
        YamlConfiguration chests = YamlConfiguration.loadConfiguration(new InputStreamReader(ReIndexed.get().getResource("dungeons_and_taverns.yml"), StandardCharsets.UTF_8));
        chests.getKeys(false).forEach(tier -> chests.getStringList(tier).forEach(table -> DNT_TIERS.put(table, tier)));
    }

    private static void books(String theme, String extra, String... chests) {
        for (String chest : chests) {
            BOOKS.put(chest, new Books(theme, extra));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onChest(LootGenerateEvent event) {
        List<ItemStack> loot = new ArrayList<>(event.getLoot());
        change(event.getLootTable().getKey(), event.getLootContext().getLocation(), loot);
        event.setLoot(loot);
    }

    @EventHandler(ignoreCancelled = true)
    public void onVault(BlockDispenseLootEvent event) {
        if (event.getLootTable() != null) {
            List<ItemStack> loot = new ArrayList<>(event.getDispensedLoot());
            change(event.getLootTable().getKey(), event.getBlock().getLocation(), loot);
            event.setDispensedLoot(loot);
        }
    }

    private static void change(NamespacedKey table, Location location, List<ItemStack> loot) {
        FileConfiguration config = ReIndexed.get().getConfig();
        String chest = table.value().startsWith("chests/") && table.namespace().equals("minecraft") ? table.value().substring(7) : "";
        if (config.getBoolean("chest-loot.enabled")) {
            ConfigurationSection tier = tier(config, table.asString(), chest);
            if (tier != null) {
                loot.forEach(stack -> enchant(stack, tier, tier.getInt("enchanted-found")));
                if (chance(tier.getInt("gear"))) {
                    Collection<ItemStack> gear = roll("gear/tier_" + tier.getName(), location, 0);
                    gear.forEach(stack -> enchant(stack, tier, tier.getInt("enchanted-extra")));
                    loot.addAll(gear);
                }
            }
            if (SPECIAL.contains(chest)) {
                if (chance(5)) {
                    loot.add(Items.gildedBook().asQuantity(RANDOM.nextInt(1, 7)));
                }
                if (chance(10)) {
                    loot.add(Items.vitalis().asQuantity(RANDOM.nextInt(8, 17)));
                }
            }
        }
        Books books = table.asString().equals("indexed:chests/swamp_hut") ? new Books("swamp_hut", null) : BOOKS.get(chest);
        if (books != null && config.getBoolean("structures.books")) {
            if (books.extra != null) {
                loot.addAll(roll(books.extra, location, 0));
            }
            loot.stream().filter(stack -> stack.getType() == Material.ENCHANTED_BOOK).forEach(book -> theme(book, books.theme, config.getInt("structures.matching-books")));
        }
    }

    private static ConfigurationSection tier(FileConfiguration config, String table, String chest) {
        if (DNT_TIERS.containsKey(table)) {
            return config.getBoolean("dungeons-and-taverns.enabled") ? config.getConfigurationSection("chest-loot.tiers." + DNT_TIERS.get(table)) : null;
        }
        ConfigurationSection tiers = config.getConfigurationSection("chest-loot.tiers");
        return tiers == null || chest.isEmpty() ? null : tiers.getKeys(false).stream().map(tiers::getConfigurationSection)
                .filter(tier -> tier != null && tier.getStringList("chests").contains(chest)).findFirst().orElse(null);
    }

    private static void enchant(ItemStack stack, ConfigurationSection tier, int chance) {
        String name = stack.getType().getKey().value();
        if (!GEAR.contains(name.substring(name.lastIndexOf('_') + 1)) || !stack.getEnchantments().isEmpty() || !chance(chance)) {
            return;
        }
        int min = Math.max(1, tier.getInt("min-level")), max = Math.max(min, tier.getInt("max-level"));
        Map<Enchantment, Integer> enchantments = Items.enchantments(stack.enchantWithLevels(RANDOM.nextInt(min, max + 1),
                RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).getTag(withDnt(tier) ? CHEST_GEAR_WITH_DNT : EnchantmentTagKeys.ON_RANDOM_LOOT), RANDOM));
        if (enchantments.containsKey(Enchantment.MENDING) && Slots.overcharged(stack, enchantments)) {
            Offer.replaceMending(stack, RANDOM, enchantments, new ArrayList<>());
        }
        Items.setEnchantments(stack, enchantments);
    }

    /** Endgame gear can also have Dungeons and Taverns enchantments. */
    private static boolean withDnt(ConfigurationSection tier) {
        FileConfiguration config = ReIndexed.get().getConfig();
        return config.getBoolean("dungeons-and-taverns.enabled") && Integer.parseInt(tier.getName()) >= config.getInt("dungeons-and-taverns.gear-from-tier");
    }

    /** Some books get an enchantment from the structure's list, the others a random one. */
    private static void theme(ItemStack book, String theme, int matching) {
        boolean fits = chance(matching);
        if (Items.enchantments(book).keySet().stream().anyMatch(DungeonsAndTaverns::owns)) {
            return; // placed there by Dungeons and Taverns itself
        }
        if (fits || Items.enchantments(book).size() <= 1) { // random books with several enchantments stay
            List<Enchantment> options = fits ? enchantments("structure_books/" + theme) : randomLoot();
            List<Enchantment> dnt = fits ? enchantments("structure_books/dnt/" + theme) : List.of();
            if (!dnt.isEmpty() && chance(ReIndexed.get().getConfig().getInt("dungeons-and-taverns.matching-books"))) {
                options = dnt;
            }
            if (!options.isEmpty()) {
                Enchantment enchantment = pick(options);
                Items.setEnchantments(book, Map.of(enchantment, RANDOM.nextInt(1, enchantment.getMaxLevel() + 1)));
            }
        }
    }

    // Shared with fishing, trades and structures

    static boolean chance(int percent) {
        return RANDOM.nextInt(100) < percent;
    }

    static int between(int min, int max) {
        return RANDOM.nextInt(min, max + 1);
    }

    static <T> T pick(List<T> options) {
        return options.get(RANDOM.nextInt(options.size()));
    }

    /** Rolls one of our loot tables. */
    static Collection<ItemStack> roll(String table, Location location, float luck) {
        LootTable loot = Bukkit.getLootTable(new NamespacedKey("indexed", table));
        if (loot == null) {
            ReIndexed.get().getSLF4JLogger().warn("The loot table {} is missing", table);
            return List.of();
        }
        return loot.populateLoot(RANDOM, new LootContext.Builder(location).luck(luck).build());
    }

    static List<Enchantment> enchantments(String tag) {
        return tagged(TagKey.create(RegistryKey.ENCHANTMENT, Key.key("indexed", tag)));
    }

    static List<Enchantment> randomLoot() {
        return tagged(EnchantmentTagKeys.ON_RANDOM_LOOT);
    }

    static List<Enchantment> tagged(TagKey<Enchantment> tag) {
        Registry<Enchantment> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
        return registry.hasTag(tag) ? registry.getTag(tag).values().stream().map(TypedKey::key).map(registry::get).toList() : List.of();
    }
}
