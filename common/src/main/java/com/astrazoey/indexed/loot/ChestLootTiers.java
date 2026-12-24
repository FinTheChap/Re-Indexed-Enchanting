package com.astrazoey.indexed.loot;

import java.util.LinkedHashMap;

/**
 * Default chest loot tiers (1 = common/safe ... 5 = endgame) and per-tier settings.
 * These are only defaults: both maps are written to and read from {@code config/indexed.json}
 * ({@code loot_table_tiers}, {@code loot_tiers}). A table with tier 0 (or not listed) is left alone.
 * <p>
 * Only top-level tables are listed. Sub-tables that are only ever nested inside another table
 * (e.g. {@code trial_chambers/reward_rare}, D&T's {@code *_base} tables) are covered by their parent.
 * Dungeons and Taverns entries are inert without D&T: their tables simply never load.
 */
public final class ChestLootTiers {

    public static final int MIN_TIER = 1;
    public static final int MAX_TIER = 5;

    private ChestLootTiers() {
    }

    public static LinkedHashMap<String, LootTierSettings> defaultTierSettings() {
        LinkedHashMap<String, LootTierSettings> map = new LinkedHashMap<>();
        //                                  gear   gear-ench  existing-ench  levels
        map.put("1", new LootTierSettings(0.30f, 0.80f, 0.60f, 5, 12));
        map.put("2", new LootTierSettings(0.40f, 0.85f, 0.70f, 10, 18));
        map.put("3", new LootTierSettings(0.55f, 0.90f, 0.80f, 15, 25));
        map.put("4", new LootTierSettings(0.65f, 0.90f, 0.85f, 22, 32));
        map.put("5", new LootTierSettings(0.80f, 0.95f, 0.90f, 30, 40));
        return map;
    }

    public static LinkedHashMap<String, Integer> defaultTableTiers() {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();

        // ---------------------------------------------------------------- Vanilla 26.3
        put(map, 1, "minecraft:chests/",
                "abandoned_mineshaft", "abandoned_camp_common_chest", "ruined_portal", "simple_dungeon",
                "shipwreck_supply", "shipwreck_map",
                "village/village_armorer", "village/village_butcher", "village/village_cartographer",
                "village/village_desert_house", "village/village_fisher", "village/village_fletcher",
                "village/village_mason", "village/village_plains_house", "village/village_savanna_house",
                "village/village_shepherd", "village/village_snowy_house", "village/village_taiga_house",
                "village/village_tannery", "village/village_temple", "village/village_toolsmith",
                "village/village_weaponsmith");
        put(map, 2, "minecraft:chests/",
                "desert_pyramid", "jungle_temple", "igloo_chest", "underwater_ruin_big", "underwater_ruin_small",
                "shipwreck_treasure", "buried_treasure", "abandoned_camp_secret_chest",
                "trial_chambers/corridor", "trial_chambers/entrance", "trial_chambers/intersection",
                "trial_chambers/intersection_barrel", "trial_chambers/supply");
        put(map, 3, "minecraft:chests/",
                "pillager_outpost", "nether_bridge", "stronghold_corridor", "stronghold_crossing",
                "bastion_other", "bastion_bridge", "bastion_hoglin_stable");
        put(map, 4, "minecraft:chests/",
                "woodland_mansion", "stronghold_library", "ancient_city", "trial_chambers/reward");
        put(map, 5, "minecraft:chests/",
                "bastion_treasure", "end_city_treasure", "ancient_city_ice_box", "trial_chambers/reward_ominous");

        // ---------------------------------------------------------------- Dungeons and Taverns (minecraft namespace, D&T-only paths)
        put(map, 1, "minecraft:chests/",
                "village/village_jungle_house", "village/village_swamp_house");
        put(map, 3, "minecraft:chests/",
                "nether_fortress/fort_inside", "nether_fortress/fort_inside_generic");
        // D&T Illager Manor: treated like the woodland mansion
        put(map, 4, "minecraft:chests/illager_mansion/",
                "ancient_city_raid_chest", "evoker_chest", "kitchen", "library_chest", "map_chest", "pillager_chest",
                "ravager_chest", "secret_room", "smithing_room", "vindicator_chest", "witch_chest", "wool");

        // ---------------------------------------------------------------- Dungeons and Taverns (nova_structures)
        put(map, 1, "nova_structures:chests/",
                "village/village_birch_house", "village/village_dappled_house", "hamlet/hamlet", "water_supply",
                "mining_supply", "firewatch_tower", "remnant_bundle_tent", "badland_miner_outpost",
                "badland_miner_outpost_forge", "badland_miner_outpost_towers",
                "cave_chambers/apple_shrine", "cave_chambers/cave_chamber_camp", "cave_chambers/cave_chamber_tree",
                "cave_chambers/copper_minner", "cave_chambers/crop_random", "cave_chambers/farmer",
                "cave_chambers/fisher", "cave_chambers/iron_miner",
                "pale_residence/pale_butcher", "pale_residence/pale_cartographer", "pale_residence/pale_cleric",
                "pale_residence/pale_farmer", "pale_residence/pale_fisher", "pale_residence/pale_fletcher",
                "pale_residence/pale_library", "pale_residence/pale_mason", "pale_residence/pale_shepherd",
                "pale_residence/pale_smith", "pale_residence/town_chest");
        put(map, 2, "nova_structures:chests/",
                "hamlet/hamlet_tresure", "well_treasure", "bunker_altar", "cave_chambers/cave_chamber_grave",
                "cave_chambers/cave_chamber_dungeon_vault",
                "desert_ruins/desert_ruin_grave", "desert_ruins/desert_ruin_house",
                "desert_ruins/desert_ruin_lesser_treasure", "desert_ruins/desert_ruin_main_temple",
                "jungle_ruins/jungle_ruins_house", "jungle_ruins/jungle_ruins_main_temple",
                "jungle_ruins/jungle_ruins_main_temple_wild",
                "conduit_ruin/conduit_ruin_big", "conduit_ruin/conduit_ruin_main", "conduit_ruin/conduit_ruin_small",
                "catacomb/catacomb_generic", "catacomb/catacomb_grave", "undead_crypts_grave",
                "small_undead_crypt/main_loot", "small_creeping_crypt/main_loot",
                "creeping_crypt/crypt_grave", "creeping_crypt/crypt_hallway",
                "skeleton_camp/camp_bogged_chart", "skeleton_camp/camp_parched_chart", "skeleton_camp/camp_stray_chart",
                "surface_dungeon/barrel_loot", "surface_dungeon/main_loot", "mangrove_witchhud",
                "witch_villa/bedroom", "witch_villa/dirty_clothes", "witch_villa/gardening",
                "witch_villa/general_storage", "witch_villa/kitchen", "witch_villa/lab", "witch_villa/library",
                "witch_villa/music_room", "witch_villa/potion_brewing", "witch_villa/pumpkin_room",
                "witch_villa/slime_room");
        put(map, 3, "nova_structures:chests/",
                "illager_camp", "illager_hideout_random", "illager_hideout_weaponry", "illager_hideout_tresure",
                "nether_skeleton_tower/skeleton_tower_camp", "pillager_outpost_kitchen", "pillager_outpost_treasure",
                "illager_barracks/barrel", "illager_barracks/catography", "illager_barracks/generic",
                "illager_barracks/smith", "illager_barracks/tower_top",
                "piglin_camp/piglin_camp_chart", "piglin_camp/piglin_camp_supply", "piglin_donjon/donjon_generic",
                "piglin_outstation/outstation_generic", "piglin_outstation/outstation_tower",
                "piglin_outstation/outstation_treasure",
                "stray_fort_archer", "stray_fort_loot_generic", "stray_fort_tresure",
                "stray_fort/stray_fort_citadel_lead", "stray_fort/stray_fort_fishing", "stray_fort/stray_fort_fletcher",
                "stray_fort/stray_fort_food", "stray_fort/stray_fort_forge", "stray_fort/stray_fort_generic",
                "stray_fort/stray_fort_library", "stray_fort/stray_fort_village",
                "nether_tower/nether_crimson_tower_chart_lesser", "nether_tower/nether_fort_tower_chart_lesser",
                "nether_tower/nether_soul_tower_chart_lesser", "nether_tower/nether_tower_chart_chest",
                "nether_tower/nether_tower_lesser", "nether_tower/nether_tower_supply",
                "nether_tower/nether_warped_tower_chart_lesser", "nether_skeleton_tower/skeleton_tower_chest",
                "nether_port/nether_port_chest", "nether_port/nether_port_supplies",
                "pale_residence/residence_basement", "pale_residence/residence_evoker", "pale_residence/residence_forge",
                "pale_residence/residence_generic", "pale_residence/residence_grave", "pale_residence/residence_kitchen",
                "pale_residence/residence_library",
                "toxic_lair/brewing", "toxic_lair/generic", "toxic_lair/kitchen", "surface_dungeon/vault_loot",
                "lone_citadel/c_banner", "lone_citadel/c_cold_barrel", "lone_citadel/c_forge", "lone_citadel/c_forge_chest",
                "lone_citadel/c_grave", "lone_citadel/c_library", "lone_citadel/c_supply", "sealing_halls/chest_generic",
                "shrine/shrine_lesser_treasure", "shrine/shrine_lesser_ominous", "shrine/combat_treasure_1",
                "shrine/combat_treasure_2", "shrine/combat_treasure_3", "shrine/tier_6/supply_barrel");
        put(map, 4, "nova_structures:chests/",
                "illager_hideout_heart_loot", "creeping_crypt/vault_creeping",
                "nether_keep/vault_keep", "nether_keep/vault_keep_chart", "nether_keep/vault_keep_generic",
                "nether_port/nether_port_vault", "nether_port/nether_port_vault_chart",
                "piglin_donjon/vault_piglin_donjon", "piglin_outstation/vault_piglin_outstation",
                "sealing_halls/vault", "shrine/combat_shrine/vault", "shrine/shrine_tower_vault",
                "shrine/combat_treasure_4", "shrine/combat_treasure_5", "shrine/tier_6/normal_vault",
                "toxic_lair/toxic_vault", "trident_trial_monument/ttm_common_vault", "lone_citadel/c_vault",
                "end_castle/supply", "end_castle/castle_bar", "end_castle/castle_brewing", "end_castle/rocket_barrel",
                "end_castle/lesser_loot", "end_lighthouse/supply_lighthouse");
        put(map, 5, "nova_structures:chests/",
                "sealing_halls/vault_boss", "sealing_halls/vault_ominous", "shrine/combat_shrine/vault_ominous",
                "shrine/vault_shrine_ominous", "shrine/tier_6/ominous_vault", "toxic_lair/toxic_boss_vault",
                "toxic_lair/toxic_ominous_vault", "trident_trial_monument/ttm_boss_vault_heart",
                "trident_trial_monument/ttm_boss_vault_trident", "lone_citadel/c_vault_boss",
                "end_castle/greater_loot", "end_castle/treasure_lighthouse", "end_castle/vault_brigattine",
                "end_castle/vault_galleon", "end_castle/vault_slope", "end_lighthouse/vault_lighthouse");
        return map;
    }

    private static void put(LinkedHashMap<String, Integer> map, int tier, String prefix, String... paths) {
        for (String path : paths) {
            map.put(prefix + path, tier);
        }
    }
}
