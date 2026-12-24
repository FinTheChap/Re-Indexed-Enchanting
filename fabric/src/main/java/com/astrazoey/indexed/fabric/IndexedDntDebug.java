package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.Constants;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.EnchantingTableOffer;
import com.astrazoey.indexed.MaxEnchantingSlots;
import com.astrazoey.indexed.Overcharge;
import com.astrazoey.indexed.compat.DungeonsAndTaverns;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.astrazoey.indexed.registry.IndexedItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Dev-only {@code /indexeddebug dnt [rolls]}: Dungeons and Taverns compatibility checks. Every line also goes to the log.
 * Without D&T installed it reports that and checks the vanilla/Indexed side only.
 */
final class IndexedDntDebug {

    /** D&T loot tables that can roll D&T enchantments and never reach an exploration map (those stall the tick). */
    private static final String[] DNT_LOOT_TABLES = {
            "minecraft:chests/illager_mansion/ancient_city_raid_chest_base", "minecraft:chests/illager_mansion/evoker_chest_base",
            "minecraft:chests/illager_mansion/library_chest", "minecraft:chests/illager_mansion/pillager_chest_base",
            "minecraft:chests/illager_mansion/secret_room", "minecraft:chests/illager_mansion/smithing_room_base",
            "minecraft:chests/illager_mansion/vindicator_chest_base",
            "nova_structures:archaelogy/desert_ruin_inside_temple", "nova_structures:archaelogy/desert_ruin_outreach", "nova_structures:archaelogy/desert_ruin_ruins",
            "nova_structures:chests/bunker_altar", "nova_structures:chests/catacomb/catacomb_generic", "nova_structures:chests/catacomb/catacomb_grave",
            "nova_structures:chests/desert_ruins/desert_ruin_grave", "nova_structures:chests/desert_ruins/desert_ruin_house",
            "nova_structures:chests/desert_ruins/desert_ruin_lesser_treasure", "nova_structures:chests/desert_ruins/desert_ruin_main_temple",
            "nova_structures:chests/dungeon_2", "nova_structures:chests/end_castle/castle_brewing", "nova_structures:chests/end_castle/greater_loot",
            "nova_structures:chests/end_castle/lesser_loot", "nova_structures:chests/end_castle/rocket_barrel", "nova_structures:chests/end_castle/treasure_lighthouse",
            "nova_structures:chests/end_castle/vault_brigattine", "nova_structures:chests/end_castle/vault_galleon", "nova_structures:chests/end_castle/vault_slope",
            "nova_structures:chests/end_lighthouse/supply_lighthouse", "nova_structures:chests/end_lighthouse/vault_lighthouse", "nova_structures:chests/firewatch_tower",
            "nova_structures:chests/illager_hideout_fishing", "nova_structures:chests/illager_hideout_heart_loot", "nova_structures:chests/illager_hideout_library",
            "nova_structures:chests/illager_hideout_weaponry", "nova_structures:chests/jungle_ruins/jungle_ruins_main_temple",
            "nova_structures:chests/lone_citadel/c_forge", "nova_structures:chests/lone_citadel/c_forge_chest", "nova_structures:chests/lone_citadel/c_grave",
            "nova_structures:chests/lone_citadel/c_library", "nova_structures:chests/lone_citadel/c_supply", "nova_structures:chests/lone_citadel/c_vault",
            "nova_structures:chests/lone_citadel/c_vault_boss", "nova_structures:chests/nether_keep/vault_keep", "nova_structures:chests/nether_keep/vault_keep_base",
            "nova_structures:chests/nether_keep/vault_keep_chart", "nova_structures:chests/nether_keep/vault_keep_generic", "nova_structures:chests/nether_port/nether_port_chest",
            "nova_structures:chests/nether_port/nether_port_supplies", "nova_structures:chests/nether_port/nether_port_vault", "nova_structures:chests/nether_port/nether_port_vault_chart",
            "nova_structures:chests/nether_skeleton_tower/skeleton_tower_chest", "nova_structures:chests/nether_tower/nether_crimson_tower_chart_lesser",
            "nova_structures:chests/nether_tower/nether_fort_tower_chart_lesser", "nova_structures:chests/nether_tower/nether_soul_tower_chart_lesser",
            "nova_structures:chests/nether_tower/nether_tower_chart_chest", "nova_structures:chests/nether_tower/nether_tower_lesser",
            "nova_structures:chests/nether_tower/nether_warped_tower_chart_lesser", "nova_structures:chests/pale_residence/pale_library",
            "nova_structures:chests/pale_residence/residence_evoker", "nova_structures:chests/pale_residence/residence_forge", "nova_structures:chests/pale_residence/residence_generic",
            "nova_structures:chests/pale_residence/residence_library", "nova_structures:chests/piglin_outstation/vault_piglin_outstation",
            "nova_structures:chests/pillager_outpost_treasure", "nova_structures:chests/sealing_halls/chest_generic", "nova_structures:chests/sealing_halls/vault",
            "nova_structures:chests/sealing_halls/vault_boss", "nova_structures:chests/sealing_halls/vault_ominous", "nova_structures:chests/shrine/combat_pot",
            "nova_structures:chests/shrine/combat_shrine/vault", "nova_structures:chests/shrine/combat_shrine/vault_ominous", "nova_structures:chests/shrine/combat_treasure_1",
            "nova_structures:chests/shrine/combat_treasure_2", "nova_structures:chests/shrine/combat_treasure_3", "nova_structures:chests/shrine/combat_treasure_4",
            "nova_structures:chests/shrine/combat_treasure_5", "nova_structures:chests/shrine/shrine_lesser_ominous", "nova_structures:chests/shrine/shrine_lesser_treasure",
            "nova_structures:chests/shrine/tier_6/normal_vault", "nova_structures:chests/shrine/tier_6/ominous_vault", "nova_structures:chests/shrine/tier_6/pots",
            "nova_structures:chests/shrine/vault_shrine_ominous", "nova_structures:chests/stray_fort/stray_fort_fletcher", "nova_structures:chests/stray_fort/stray_fort_forge",
            "nova_structures:chests/stray_fort/stray_fort_generic", "nova_structures:chests/stray_fort/stray_fort_library", "nova_structures:chests/stray_fort/stray_fort_village",
            "nova_structures:chests/stray_fort_archer", "nova_structures:chests/toxic_lair/brewing", "nova_structures:chests/toxic_lair/toxic_boss_vault",
            "nova_structures:chests/toxic_lair/toxic_ominous_vault", "nova_structures:chests/toxic_lair/toxic_vault", "nova_structures:chests/trident_trial_monument/ttm_boss_vault_heart",
            "nova_structures:chests/trident_trial_monument/ttm_boss_vault_trident", "nova_structures:chests/trident_trial_monument/ttm_common_vault",
            "nova_structures:chests/undead_crypts_grave", "nova_structures:chests/witch_villa/library", "nova_structures:equipment/lone_citadel/normal_ranged",
            "nova_structures:equipment/lone_citadel/ranged", "nova_structures:equipment/normal_mobs/wither_skeleton", "nova_structures:equipment/sealing_halls/melee",
            "nova_structures:equipment/sealing_halls/melee_ominous", "nova_structures:equipment/sealing_halls/ranged", "nova_structures:equipment/sealing_halls/ranged_ominous",
            "nova_structures:equipment/shrine/tier_6_normal", "nova_structures:equipment/toxic_lair/ranged", "nova_structures:pots/pot_basic",
            "nova_structures:pots/pot_desert_ruin", "nova_structures:pots/pot_generic_ruin", "nova_structures:pots/pot_jungle_ruin", "nova_structures:pots/pot_wild_ruin",
            "nova_structures:pots/pot_witch_villa", "nova_structures:pots/sealing_halls/sealing_pot", "nova_structures:spawners/end_castle/endermite_ominous",
            "nova_structures:spawners/nether_keep/ominous", "nova_structures:spawners/nether_port/ominous", "nova_structures:spawners/sealing_halls/boss",
            "nova_structures:spawners/undead_crypt/ominous"};

    private IndexedDntDebug() {
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        Constants.LOG.info("[indexeddebug dnt] {}", text);
    }

    static boolean isDnt(Holder<Enchantment> h) {
        return h.unwrapKey().map(DungeonsAndTaverns::isDntEnchantment).orElse(false);
    }

    private static String name(Holder<Enchantment> h) {
        return h.unwrapKey().map(k -> k.identifier().toString()).orElse("?");
    }

    static int run(CommandContext<CommandSourceStack> ctx, int rolls) {
        ServerLevel level = ctx.getSource().getLevel();
        Registry<Enchantment> registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<Holder<Enchantment>> dnt = registry.listElements().<Holder<Enchantment>>map(h -> h).filter(IndexedDntDebug::isDnt)
                .sorted((a, b) -> name(a).compareTo(name(b))).toList();
        say(ctx, "== D&T enchantments registered: " + dnt.size() + " (expect 18 with D&T, 0 without)");
        try {
            definitions(ctx, level, dnt);
            tableRolls(ctx, level, registry, rolls);
            if (!dnt.isEmpty()) {
                lootRolls(ctx, level, registry, dnt, rolls);
                enchantCommand(ctx, level, dnt);
                anvil(ctx, level, registry);
                overchargedRepair(ctx, level, registry);
            }
            otherLootStaysClean(ctx, level, registry, rolls);
        } catch (Exception e) {
            say(ctx, "FAILED with exception: " + e);
            Constants.LOG.error("indexeddebug dnt failed", e);
        }
        say(ctx, "== done");
        return 1;
    }

    // ---------------------------------------------------------------- 1) definitions and per-level values

    private static void definitions(CommandContext<CommandSourceStack> ctx, ServerLevel level, List<Holder<Enchantment>> dnt) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        for (Holder<Enchantment> h : dnt) {
            Enchantment e = h.value();
            String exclusive = e.exclusiveSet().stream().map(IndexedDntDebug::name).collect(Collectors.joining(","));
            TextColor color = Enchantment.getFullname(h, 1).getStyle().getColor();
            say(ctx, String.format("%s max=%d curse=%s loot_only=%s in_table=%s weight=%d name@I color=%s exclusive=[%s]",
                    name(h), e.getMaxLevel(), h.is(EnchantmentTags.CURSE), h.is(IndexedEnchantmentTags.LOOT_ONLY),
                    h.is(EnchantmentTags.IN_ENCHANTING_TABLE), e.getWeight(), color == null ? "default" : color.serialize(), exclusive));
            JsonElement effects = EnchantmentEffectComponents.CODEC.encodeStart(ops, e.effects()).getOrThrow();
            List<String> values = new ArrayList<>();
            collectLevelValues(effects, "", e.getMaxLevel(), values);
            values.forEach(v -> say(ctx, "    " + v));
        }
    }

    /** Prints every non-constant LevelBasedValue (and constant random-chance amounts) evaluated at I..max. */
    private static void collectLevelValues(JsonElement node, String path, int max, List<String> out) {
        if (node instanceof JsonObject object) {
            JsonElement type = object.get("type");
            if (type != null && type.isJsonPrimitive()) {
                String t = type.getAsString();
                if (t.endsWith("linear") || t.endsWith("lookup") || t.endsWith("clamped") || t.endsWith("fraction") || t.endsWith("levels_squared") || t.endsWith("exponent")) {
                    Optional<LevelBasedValue> value = LevelBasedValue.CODEC.parse(JsonOps.INSTANCE, object).result();
                    if (value.isPresent()) {
                        StringBuilder sb = new StringBuilder(shortPath(path)).append(": ");
                        for (int l = 1; l <= max; l++) {
                            sb.append(l > 1 ? " / " : "").append(String.format("%.4g", value.get().calculate(l)));
                        }
                        out.add(sb.toString());
                        return;
                    }
                }
                if (t.endsWith("enchantment_level") && object.get("amount") instanceof JsonElement amount && amount.isJsonPrimitive()) {
                    out.add(shortPath(path) + ": chance " + amount.getAsFloat() + " (all levels)");
                }
            }
            object.asMap().forEach((k, v) -> {
                if (k.endsWith("periodic_tick") && v.isJsonPrimitive()) {
                    out.add(shortPath(path) + ": periodic_tick " + v.getAsInt());
                }
                collectLevelValues(v, path + "/" + k, max, out);
            });
        } else if (node instanceof JsonArray array) {
            for (int i = 0; i < array.size(); i++) {
                collectLevelValues(array.get(i), path + "[" + i + "]", max, out);
            }
        }
    }

    private static String shortPath(String path) {
        String[] parts = path.split("/");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty() || p.startsWith("terms") || p.equals("effect") || p.equals("requirements") || p.equals("effects")) continue;
            sb.append(sb.isEmpty() ? "" : ".").append(p.replace("minecraft:", ""));
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- 2) enchanting table + Gilded Book rolls

    private static void tableRolls(CommandContext<CommandSourceStack> ctx, ServerLevel level, Registry<Enchantment> registry, int rolls) throws ReflectiveOperationException {
        long inTable = registry.get(EnchantmentTags.IN_ENCHANTING_TABLE).map(s -> s.stream().filter(IndexedDntDebug::isDnt).count()).orElse(0L);
        long lootOnly = registry.get(IndexedEnchantmentTags.LOOT_ONLY).map(HolderSet::size).orElse(0);
        say(ctx, "== #minecraft:in_enchanting_table contains " + inTable + " D&T enchantments (expect 0); #indexed:loot_only has " + lootOnly + " entries");

        // Without D&T books in the shelves there must be no D&T enchantments (copying them: IndexedMechanicsDebug#dntCopies)
        BlockPos table = new BlockPos(8, 200, 8);
        List<Holder<Enchantment>> books = registry.listElements().filter(e -> !e.is(IndexedEnchantmentTags.LOOT_ONLY)).<Holder<Enchantment>>map(h -> h).toList();
        IndexedMechanicsDebug.placeTable(level, table, 15, 5, i -> {
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            EnchantmentHelper.updateEnchantments(book, m -> m.set(books.get(i % books.size()), 1));
            return book;
        });
        RandomSource random = RandomSource.create(4242L);

        Item[] items = {Items.BOOK, IndexedItems.GOLD_BOUND_BOOK, Items.DIAMOND_SWORD, Items.NETHERITE_AXE, Items.BOW, Items.CROSSBOW, Items.TRIDENT,
                Items.MACE, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_BOOTS, Items.DIAMOND_PICKAXE, Items.FISHING_ROD, Items.GOLDEN_HELMET};
        int dntPicks = 0;
        int totalPicks = 0;
        for (Item item : items) {
            int itemDnt = 0;
            int itemPicks = 0;
            for (int i = 0; i < rolls; i++) {
                List<EnchantmentInstance> picked = EnchantingTableOffer.roll(level, table, new ItemStack(item), random).enchantments();
                for (EnchantmentInstance e : picked) {
                    itemPicks++;
                    if (isDnt(e.enchantment()) || e.enchantment().is(IndexedEnchantmentTags.LOOT_ONLY)) {
                        itemDnt++;
                    }
                }
            }
            dntPicks += itemDnt;
            totalPicks += itemPicks;
            say(ctx, String.format("table %s x%d: %d enchantments picked, D&T/loot-only %d", BuiltInRegistries.ITEM.getKey(item), rolls, itemPicks, itemDnt));
        }
        say(ctx, "table + Gilded Book TOTAL: " + totalPicks + " picks, D&T/loot-only " + dntPicks + (dntPicks == 0 && totalPicks > 0 ? " (PASS)" : " (FAIL)"));
        IndexedMechanicsDebug.clearTable(level, table);
    }

    // ---------------------------------------------------------------- 3) D&T loot tables

    private static void lootRolls(CommandContext<CommandSourceStack> ctx, ServerLevel level, Registry<Enchantment> registry, List<Holder<Enchantment>> dnt, int rolls) {
        FakePlayer player = FakePlayer.get(level);
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withOptionalParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.CHEST);
        Map<String, TreeMap<Integer, Integer>> levels = new TreeMap<>();
        int outOfRange = 0;
        int tableRolls = Math.max(1, rolls / 10);
        int errors = 0;
        int dntOnGearOverchargedWithMending = 0;
        for (String id : DNT_LOOT_TABLES) {
            ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(id));
            LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
            if (table == LootTable.EMPTY) {
                say(ctx, "loot " + id + ": missing");
                continue;
            }
            try {
                for (int i = 0; i < tableRolls; i++) {
                    for (ItemStack stack : table.getRandomItems(params)) {
                        if (Overcharge.isOvercharged(stack) && Overcharge.hasMending(stack)) dntOnGearOverchargedWithMending++;
                        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
                        for (var entry : enchantments.entrySet()) {
                            if (!isDnt(entry.getKey())) continue;
                            int lvl = entry.getIntValue();
                            levels.computeIfAbsent(name(entry.getKey()), k -> new TreeMap<>()).merge(lvl, 1, Integer::sum);
                            if (lvl < 1 || lvl > entry.getKey().value().getMaxLevel()) outOfRange++;
                        }
                    }
                }
            } catch (Exception e) {
                errors++;
                say(ctx, "loot " + id + ": error " + e);
            }
        }
        say(ctx, "== D&T loot: " + DNT_LOOT_TABLES.length + " tables x" + tableRolls + " rolls, level histogram per enchantment (level=count):");
        for (Holder<Enchantment> h : dnt) {
            TreeMap<Integer, Integer> hist = levels.get(name(h));
            say(ctx, "  " + name(h) + " (max " + h.value().getMaxLevel() + "): " + (hist == null ? "not rolled" : hist.toString()));
        }
        say(ctx, "D&T loot: levels outside 1..max " + outOfRange + ", table errors " + errors + ", Overcharged gear with Mending " + dntOnGearOverchargedWithMending
                + (outOfRange == 0 && errors == 0 && dntOnGearOverchargedWithMending == 0 ? " (PASS)" : " (FAIL)"));
    }

    // ---------------------------------------------------------------- 4) /enchant @s <dnt> <level>

    private static void enchantCommand(CommandContext<CommandSourceStack> ctx, ServerLevel level, List<Holder<Enchantment>> dnt) {
        FakePlayer player = FakePlayer.get(level);
        CommandSourceStack source = ctx.getSource().withEntity(player).withSuppressedOutput();
        var dispatcher = level.getServer().getCommands().getDispatcher();
        int mismatches = 0;
        say(ctx, "== /enchant @s <id> <level> on a fresh supported item (ok = applied, rejected = refused)");
        for (Holder<Enchantment> h : dnt) {
            Item item = h.value().definition().supportedItems().stream().findFirst().map(Holder::value).orElse(Items.STICK);
            int max = h.value().getMaxLevel();
            StringBuilder sb = new StringBuilder(name(h) + " on " + BuiltInRegistries.ITEM.getKey(item) + " (max " + max + "):");
            for (int lvl : new int[]{1, max, 5, max + 1}) {
                player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
                boolean ok;
                try {
                    ok = dispatcher.execute("enchant @s " + name(h) + " " + lvl, source) > 0;
                } catch (CommandSyntaxException e) {
                    ok = false;
                }
                boolean expected = lvl <= max;
                if (ok != expected) mismatches++;
                sb.append(" ").append(lvl).append("=").append(ok ? "ok" : "rejected");
            }
            say(ctx, "  " + sb);
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        say(ctx, "/enchant: mismatches vs max level " + mismatches + (mismatches == 0 ? " (PASS)" : " (FAIL)"));
    }

    // ---------------------------------------------------------------- 5) anvil combines

    private static void anvil(CommandContext<CommandSourceStack> ctx, ServerLevel level, Registry<Enchantment> registry) {
        say(ctx, "== anvil combines (real AnvilMenu, Indexed linear addition)");
        anvilCase(ctx, level, registry, "Outreach II + III book -> V", book(registry, DungeonsAndTaverns.OUTREACH, 2), book(registry, DungeonsAndTaverns.OUTREACH, 3), DungeonsAndTaverns.OUTREACH, 5);
        anvilCase(ctx, level, registry, "Outreach III + III book -> V (clamped)", book(registry, DungeonsAndTaverns.OUTREACH, 3), book(registry, DungeonsAndTaverns.OUTREACH, 3), DungeonsAndTaverns.OUTREACH, 5);
        anvilCase(ctx, level, registry, "Spiteful I + III book -> IV", book(registry, DungeonsAndTaverns.SPITEFUL, 1), book(registry, DungeonsAndTaverns.SPITEFUL, 3), DungeonsAndTaverns.SPITEFUL, 4);
        anvilCase(ctx, level, registry, "Ghasted II + II book -> III (stays III)", book(registry, DungeonsAndTaverns.GHASTED, 2), book(registry, DungeonsAndTaverns.GHASTED, 2), DungeonsAndTaverns.GHASTED, 3);
        anvilCase(ctx, level, registry, "Wither Coated III + II book -> V", book(registry, DungeonsAndTaverns.WITHER_COATED, 3), book(registry, DungeonsAndTaverns.WITHER_COATED, 2), DungeonsAndTaverns.WITHER_COATED, 5);
        anvilCase(ctx, level, registry, "Swift Soar III + II book -> V", book(registry, DungeonsAndTaverns.SWIFT_SOAR, 3), book(registry, DungeonsAndTaverns.SWIFT_SOAR, 2), DungeonsAndTaverns.SWIFT_SOAR, 5);
        anvilCase(ctx, level, registry, "Hydro Veil III + II book -> V", book(registry, DungeonsAndTaverns.HYDRO_VEIL, 3), book(registry, DungeonsAndTaverns.HYDRO_VEIL, 2), DungeonsAndTaverns.HYDRO_VEIL, 5);
        anvilCase(ctx, level, registry, "Antidote I + I book -> I", book(registry, DungeonsAndTaverns.ANTIDOTE, 1), book(registry, DungeonsAndTaverns.ANTIDOTE, 1), DungeonsAndTaverns.ANTIDOTE, 1);
        anvilCase(ctx, level, registry, "Bow Power V + Blowthrough II book (compatible)", gear(registry, Items.BOW, Enchantments.POWER, 5), book(registry, DungeonsAndTaverns.BLOWTHROUGH, 2), DungeonsAndTaverns.BLOWTHROUGH, 2);
        anvilCase(ctx, level, registry, "Bow Infinity I + Tri-Shot III book (compatible)", gear(registry, Items.BOW, Enchantments.INFINITY, 1), book(registry, DungeonsAndTaverns.TRI_SHOT, 3), DungeonsAndTaverns.TRI_SHOT, 3);
        anvilCase(ctx, level, registry, "Crossbow Multishot I + Gravity II book (compatible)", gear(registry, Items.CROSSBOW, Enchantments.MULTISHOT, 1), book(registry, DungeonsAndTaverns.GRAVITY, 2), DungeonsAndTaverns.GRAVITY, 2);
        anvilCase(ctx, level, registry, "Crossbow Ghasted I + Gravity II book (exclusive)", gear(registry, Items.CROSSBOW, DungeonsAndTaverns.GHASTED, 1), book(registry, DungeonsAndTaverns.GRAVITY, 2), DungeonsAndTaverns.GRAVITY, 0);
        anvilCase(ctx, level, registry, "Crossbow Ghasted I + Multishot I book (exclusive)", gear(registry, Items.CROSSBOW, DungeonsAndTaverns.GHASTED, 1), book(registry, Enchantments.MULTISHOT, 1), Enchantments.MULTISHOT, 0);
        anvilCase(ctx, level, registry, "Chestplate Protection II + Antidote book (compatible)", gear(registry, Items.IRON_CHESTPLATE, Enchantments.PROTECTION, 2), book(registry, DungeonsAndTaverns.ANTIDOTE, 1), DungeonsAndTaverns.ANTIDOTE, 1);
        anvilCase(ctx, level, registry, "Pickaxe Mending I + Photosynthesis book (exclusive)", gear(registry, Items.IRON_PICKAXE, Enchantments.MENDING, 1), book(registry, DungeonsAndTaverns.PHOTOSYNTHESIS, 1), DungeonsAndTaverns.PHOTOSYNTHESIS, 0);
        anvilCase(ctx, level, registry, "Elytra Unbreaking I + Wax Wings book (compatible in D&T 5)", gear(registry, Items.ELYTRA, Enchantments.UNBREAKING, 1), book(registry, DungeonsAndTaverns.WAX_WINGS, 1), DungeonsAndTaverns.WAX_WINGS, 1);
        anvilCase(ctx, level, registry, "Sword Sharpness V + Illager's Bane II book (compatible)", gear(registry, Items.IRON_SWORD, Enchantments.SHARPNESS, 5), book(registry, DungeonsAndTaverns.ILLAGERS_BANE, 2), DungeonsAndTaverns.ILLAGERS_BANE, 2);
        anvilCase(ctx, level, registry, "Boots Soul Speed I + Traveler II book (compatible)", gear(registry, Items.IRON_BOOTS, Enchantments.SOUL_SPEED, 1), book(registry, DungeonsAndTaverns.TRAVELER, 2), DungeonsAndTaverns.TRAVELER, 2);

        // Wax Wings is a curse: it frees a slot like other curses
        ItemStack elytra = gear(registry, Items.ELYTRA, DungeonsAndTaverns.WAX_WINGS, 1);
        say(ctx, "  Elytra with Wax Wings: slot count " + MaxEnchantingSlots.getCurrent(elytra) + " (curse = -1, expect -1)");

        // Cap: gear already at its cap + a D&T book -> result is Overcharged, can't be taken
        ItemStack sword = new ItemStack(Items.GOLDEN_SWORD);
        int cap = MaxEnchantingSlots.getEnchantType(sword).getMaxEnchantingSlots();
        int remaining = cap;
        for (ResourceKey<Enchantment> key : List.of(Enchantments.SHARPNESS, Enchantments.LOOTING, Enchantments.UNBREAKING, Enchantments.FIRE_ASPECT)) {
            if (remaining <= 0) break;
            int lvl = Math.min(5, remaining);
            sword.enchant(registry.getOrThrow(key), lvl);
            remaining -= lvl;
        }
        ItemStack result = combine(level, sword, book(registry, DungeonsAndTaverns.SPITEFUL, 2));
        say(ctx, String.format("  Golden sword at cap %d (slots %d) + Spiteful II book: result slots %d, Overcharged %s, can take %s (expect Overcharged=true, can take=false)",
                cap, MaxEnchantingSlots.getCurrent(sword), MaxEnchantingSlots.getCurrent(result), Overcharge.isOvercharged(result), lastMayPickup));
    }

    private static boolean lastMayPickup;

    private static void anvilCase(CommandContext<CommandSourceStack> ctx, ServerLevel level, Registry<Enchantment> registry, String label, ItemStack left, ItemStack right,
                                  ResourceKey<Enchantment> check, int expectedLevel) {
        ItemStack result = combine(level, left, right);
        int got = result.isEmpty() ? 0 : EnchantmentHelper.getEnchantmentsForCrafting(result).getLevel(registry.getOrThrow(check));
        say(ctx, "  " + label + ": result " + (result.isEmpty() ? "(none)" : check.identifier().getPath() + " " + got) + (got == expectedLevel ? " PASS" : " FAIL (expected " + expectedLevel + ")"));
    }

    private static ItemStack combine(ServerLevel level, ItemStack left, ItemStack right) {
        FakePlayer player = FakePlayer.get(level);
        player.experienceLevel = 1000;
        AnvilMenu menu = new AnvilMenu(0, player.getInventory());
        menu.getSlot(AnvilMenu.INPUT_SLOT).set(left.copy());
        menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(right.copy());
        menu.createResult();
        ItemStack result = menu.getSlot(AnvilMenu.RESULT_SLOT).getItem().copy();
        lastMayPickup = !result.isEmpty() && menu.getSlot(AnvilMenu.RESULT_SLOT).mayPickup(player);
        menu.getSlot(AnvilMenu.INPUT_SLOT).set(ItemStack.EMPTY);
        menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(ItemStack.EMPTY);
        return result;
    }

    private static ItemStack book(Registry<Enchantment> registry, ResourceKey<Enchantment> key, int lvl) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.updateEnchantments(book, m -> m.set(registry.getOrThrow(key), lvl));
        return book;
    }

    private static ItemStack gear(Registry<Enchantment> registry, Item item, ResourceKey<Enchantment> key, int lvl) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(registry.getOrThrow(key), lvl);
        return stack;
    }

    // ---------------------------------------------------------------- 6) enchantment-driven repair on Overcharged gear

    private static void overchargedRepair(CommandContext<CommandSourceStack> ctx, ServerLevel level, Registry<Enchantment> registry) {
        FakePlayer player = FakePlayer.get(level);
        ChangeItemDamage repair = new ChangeItemDamage(LevelBasedValue.constant(-1));
        ChangeItemDamage wear = new ChangeItemDamage(LevelBasedValue.constant(1));
        for (boolean overcharged : new boolean[]{false, true}) {
            ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
            pick.enchant(registry.getOrThrow(DungeonsAndTaverns.PHOTOSYNTHESIS), 1);
            if (overcharged) {
                int cap = MaxEnchantingSlots.getEnchantType(pick).getMaxEnchantingSlots();
                pick.enchant(registry.getOrThrow(Enchantments.EFFICIENCY), 5);
                pick.enchant(registry.getOrThrow(Enchantments.LOOTING), 5); // no Unbreaking: it would absorb the wear check
                pick.enchant(registry.getOrThrow(Enchantments.FORTUNE), Math.min(5, Math.max(1, cap)));
            }
            pick.setDamageValue(100);
            player.setItemSlot(EquipmentSlot.MAINHAND, pick);
            EnchantedItemInUse use = new EnchantedItemInUse(pick, EquipmentSlot.MAINHAND, player);
            for (int i = 0; i < 10; i++) repair.apply(level, 1, use, player, player.position());
            int afterRepair = pick.getDamageValue();
            wear.apply(level, 1, use, player, player.position());
            say(ctx, String.format("  Photosynthesis-style repair x10 on %s pickaxe (Overcharged=%s): damage 100 -> %d, then +1 wear -> %d (expect %s)",
                    overcharged ? "an Overcharged" : "a normal", Overcharge.isOvercharged(pick), afterRepair, pick.getDamageValue(),
                    overcharged ? "100 then 101" : "90 then 91"));
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    // ---------------------------------------------------------------- 7) non-D&T loot never gets D&T enchantments

    private static void otherLootStaysClean(CommandContext<CommandSourceStack> ctx, ServerLevel level, Registry<Enchantment> registry, int rolls) {
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        var lootRegistry = level.getServer().reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE);
        int[] dntFound = {0};
        int[] stacks = {0};
        int tableRolls = Math.max(1, rolls / 10);
        lootRegistry.listElementIds().filter(k -> k.identifier().getNamespace().equals("indexed")
                && (CommonClass.getConfig().getLootDntEnchantmentsMinTier() == 0 || IndexedChestLoot.gearTableTier(k.identifier()) < CommonClass.getConfig().getLootDntEnchantmentsMinTier())
                && !k.equals(CommonClass.SWAMP_HUT_CHEST)).forEach(key -> {
            LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
            for (int i = 0; i < tableRolls; i++) {
                for (ItemStack stack : table.getRandomItems(params)) {
                    stacks[0]++;
                    if (EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream().anyMatch(IndexedDntDebug::isDnt)) dntFound[0]++;
                }
            }
        });
        say(ctx, "== Indexed loot tables (without gear tiers and chests that include D&T on purpose) x" + tableRolls + ": " + stacks[0] + " stacks, with D&T enchantments " + dntFound[0] + (dntFound[0] == 0 ? " (PASS)" : " (FAIL)"));

        // Mending swap on Overcharged loot picks from the full registry minus #indexed:loot_only
        LootItemFunction addMending = EnchantRandomlyFunction.randomEnchantment().withOneOf(HolderSet.direct(registry.getOrThrow(Enchantments.MENDING))).build();
        LootContext lootContext = new LootContext.Builder(params).create(Optional.empty());
        int replacedWithDnt = 0;
        int replaced = 0;
        for (int i = 0; i < rolls; i++) {
            ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
            int cap = MaxEnchantingSlots.getEnchantType(stack).getMaxEnchantingSlots();
            stack.enchant(registry.getOrThrow(Enchantments.SHARPNESS), Math.min(5, cap));
            if (cap > 5) stack.enchant(registry.getOrThrow(Enchantments.UNBREAKING), Math.min(5, cap - 5));
            if (cap > 10) stack.enchant(registry.getOrThrow(Enchantments.LOOTING), Math.min(5, cap - 10));
            ItemStack result = addMending.apply(stack, lootContext);
            if (!Overcharge.hasMending(result)) replaced++;
            if (EnchantmentHelper.getEnchantmentsForCrafting(result).keySet().stream().anyMatch(IndexedDntDebug::isDnt)) replacedWithDnt++;
        }
        say(ctx, "Mending swap on Overcharged loot x" + rolls + ": replaced " + replaced + ", replaced by a D&T enchantment " + replacedWithDnt + (replacedWithDnt == 0 ? " (PASS)" : " (FAIL)"));
    }
}
