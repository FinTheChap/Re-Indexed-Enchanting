package com.astrazoey.indexed.fabric;

import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import com.astrazoey.indexed.Enchants;
import net.minecraft.core.registries.BuiltInRegistries;
import com.astrazoey.indexed.Fishing;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import com.astrazoey.indexed.Constants;
import com.astrazoey.indexed.registry.IndexedItems;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import com.astrazoey.indexed.EnchantCosts;
import com.astrazoey.indexed.EnchantingTableOffer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;

import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.trading.MerchantOffer;

import com.astrazoey.indexed.CommonClass;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.level.levelgen.structure.structures.SwampHutPiece;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Dev-only PASS/FAIL checks behind {@code /indexeddebug mechanics}. */
final class IndexedMechanicsDebug {

    private static CommandContext<CommandSourceStack> ctx;
    private static ServerLevel level;
    private static int failures;

    private IndexedMechanicsDebug() {
    }

    static int run(CommandContext<CommandSourceStack> context) {
        ctx = context;
        level = context.getSource().getLevel();
        failures = 0;
        section("anvil", IndexedMechanicsDebug::anvil);
        section("anvil block", IndexedMechanicsDebug::anvilBlock);
        section("enchanting table", IndexedMechanicsDebug::table);
        section("table books", IndexedMechanicsDebug::tableBooks);
        section("D&T books in shelves", IndexedMechanicsDebug::dntCopies);
        section("villager books", IndexedMechanicsDebug::villagerBooks);
        section("structure books", IndexedMechanicsDebug::structureBooks);
        section("fishing", IndexedMechanicsDebug::fishing);
        section("biomes", IndexedMechanicsDebug::biomes);
        section("vanilla enchantments", IndexedMechanicsDebug::enchantments);
        section("other mods", IndexedMechanicsDebug::otherMods);
        section("structures", IndexedMechanicsDebug::structures);
        section("sculk and XP bottles", IndexedMechanicsDebug::sculk);
        section("night XP", IndexedMechanicsDebug::nightXp);
        section("grindstone", IndexedMechanicsDebug::grindstone);
        section("combat", IndexedMechanicsDebug::combat);
        section("mob gear", IndexedMechanicsDebug::mobGear);
        section("switches", IndexedMechanicsDebug::switches);
        say("== mechanics done, failures: " + failures);
        return failures == 0 ? 1 : 0;
    }

    /** Whether every switch in the config does what it says. Also right with other settings, unlike the checks above. */
    static int runSwitches(CommandContext<CommandSourceStack> context) {
        return runOne(context, "switches", IndexedMechanicsDebug::switches);
    }

    static int runBiomes(CommandContext<CommandSourceStack> context) {
        return runOne(context, "biomes", () -> {
            biomes();
            otherMods();
        });
    }

    private static int runOne(CommandContext<CommandSourceStack> context, String name, Runnable checks) {
        ctx = context;
        level = context.getSource().getLevel();
        failures = 0;
        section(name, checks);
        say("== mechanics done, failures: " + failures);
        return failures == 0 ? 1 : 0;
    }

    private static void switches() {
        var settings = com.astrazoey.indexed.MechanicSettings.get();
        var startup = com.astrazoey.indexed.MechanicSettings.startup();
        FakePlayer player = FakePlayer.get(level);

        placeTable(level, TABLE, 15, 5, i -> stack(Items.ENCHANTED_BOOK, Enchantments.MOB_LOOTING, 5));
        boolean marked = true, unmarked = true, vanillaPrice = true;
        for (int i = 0; i < 60; i++) {
            EnchantmentMenu menu = new EnchantmentMenu(1, player.getInventory(), ContainerLevelAccess.create(level, TABLE));
            menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 64));
            menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
            player.experienceLevel = 100;
            if (!menu.clickMenuButton(player, i % 3)) continue;
            boolean mark = Enchants.tableLevelsPaid(menu.getSlot(0).getItem()) != null;
            marked &= mark;
            unmarked &= !mark;
            vanillaPrice &= player.experienceLevel == 99 - i % 3 && menu.getSlot(1).getItem().getCount() == 63 - i % 3;
            menu.getSlot(0).set(ItemStack.EMPTY);
            menu.getSlot(1).set(ItemStack.EMPTY);
        }
        check("new_enchanting_table", true, settings.new_enchanting_table ? marked : unmarked && vanillaPrice);
        int copies = 0;
        for (EnchantingTableOffer offer : rolls(Items.DIAMOND_SWORD, 100)) copies += offer.copies().size();
        check("shelf_copies", settings.shelf_copies, copies > 0);
        clearTable(level, TABLE);

        check("material_repairs", settings.material_repairs, !anvil(damaged(stack(Items.DIAMOND_SWORD)), new ItemStack(Items.DIAMOND)).equals("none"));
        check("Vitalis always repairs", true, !anvil(damaged(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 1)), new ItemStack(IndexedItems.VITALIS, 64)).equals("none"));
        String combined = anvil(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 2), stack(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 1));
        check("new_anvil_costs", settings.new_anvil_costs, combined.equals("5/0/true"));
        check("the anvil still combines: " + combined, true, combined.endsWith("/0/true"));
        BlockPos pos = new BlockPos(0, 200, 0);
        level.setBlockAndUpdate(pos, Blocks.DAMAGED_ANVIL.defaultBlockState());
        ItemStack iron = new ItemStack(Items.IRON_BLOCK, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, iron);
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        check("anvil_block_repair", settings.anvil_block_repair, level.getBlockState(pos).is(Blocks.CHIPPED_ANVIL));
        level.removeBlock(pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        String ground = grind(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5), ItemStack.EMPTY);
        check("new_grindstone (" + ground + ")", settings.new_grindstone, !ground.startsWith("0/"));

        int books = 0;
        var brush = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.ARCHAEOLOGY);
        for (int i = 0; i < 400; i++) {
            for (ItemStack stack : lootTable("minecraft:archaeology/trail_ruins_rare").getRandomItems(brush, level.getRandom().nextLong())) if (stack.is(Items.ENCHANTED_BOOK)) books++;
        }
        check("structure_books, Trail Ruins", settings.structure_books, books > 0);
        books = 0;
        var chest = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        for (int i = 0; i < 300; i++) {
            for (ItemStack stack : lootTable("minecraft:chests/ruined_portal").getRandomItems(chest, level.getRandom().nextLong())) if (stack.is(Items.ENCHANTED_BOOK)) books++;
        }
        check("structure_books, Ruined Portal", settings.structure_books, books > 0);
        BoundingBox box = BoundingBox.orientBox(8, 220, 8, -4, -1, 0, 14, 11, 15, Direction.NORTH);
        var generator = level.getChunkSource().getGenerator();
        new StrongholdPieces.Library(0, RandomSource.create(5L), box, Direction.NORTH).postProcess(level, level.structureManager(), generator, RandomSource.create(5L), BoundingBox.infinite(), new ChunkPos(0, 0), BlockPos.ZERO);
        check("stronghold_display", settings.stronghold_display, BlockPos.betweenClosedStream(box).anyMatch(p -> level.getBlockState(p).is(Blocks.OBSIDIAN)));
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (level.getBlockEntity(p) instanceof net.minecraft.world.Clearable clearable) clearable.clearContent();
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
        }
        Runnable clearChests = () -> BlockPos.betweenClosedStream(-2, level.getMinBuildHeight(), -2, 12, level.getMaxBuildHeight() - 1, 12).filter(p -> level.getBlockState(p).is(Blocks.CHEST)).map(BlockPos::immutable).toList().forEach(p -> level.removeBlock(p, false));
        clearChests.run();
        new SwampHutPiece(RandomSource.create(3L), 0, 0).postProcess(level, level.structureManager(), generator, RandomSource.create(3L), BoundingBox.infinite(), new ChunkPos(0, 0), BlockPos.ZERO);
        check("a swamp hut was placed", true, BlockPos.betweenClosedStream(-2, level.getMinBuildHeight(), -2, 12, level.getMaxBuildHeight() - 1, 12).anyMatch(p -> level.getBlockState(p).is(Blocks.CRAFTING_TABLE)));
        check("swamp_hut_chest", settings.swamp_hut_chest, BlockPos.betweenClosedStream(-2, level.getMinBuildHeight(), -2, 12, level.getMaxBuildHeight() - 1, 12).anyMatch(p -> level.getBlockState(p).is(Blocks.CHEST)));
        clearChests.run();

        // Real catches: vanilla fishing never gives these
        BlockPos water = new BlockPos(8, 240, 8);
        for (BlockPos p : BlockPos.betweenClosed(water.offset(-3, -2, -3), water.offset(3, 0, 3))) level.setBlock(p, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        player.setPos(8.5, 242, 8.5);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLOW_INK_SAC, 64));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
        var modern = java.util.Set.of(Items.EXPERIENCE_BOTTLE, Items.PRISMARINE_SHARD, Items.CLAY_BALL, Items.IRON_NUGGET, Items.IRON_INGOT, Items.GOLD_NUGGET, Items.GOLD_INGOT);
        int found = 0, caught = 0;
        try {
            var nibble = FishingHook.class.getDeclaredField("nibble");
            nibble.setAccessible(true);
            var openWater = FishingHook.class.getDeclaredField("openWater");
            openWater.setAccessible(true);
            for (int i = 0; i < 300; i++) {
                FishingHook hook = hook(player, water, 0);
                nibble.setInt(hook, 40);
                openWater.setBoolean(hook, true);
                hook.retrieve(new ItemStack(Items.FISHING_ROD));
                for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(water).inflate(8))) {
                    caught++;
                    if (modern.contains(item.getItem().getItem())) found++;
                    item.discard();
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        check("something is caught every time", 300, caught);
        check("new_fishing (" + found + " of 300)", settings.new_fishing, found > 0);
        check("bait_power", settings.new_fishing && settings.bait_power, player.getOffhandItem().getCount() < 64);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (BlockPos p : BlockPos.betweenClosed(water.offset(-3, -2, -3), water.offset(3, 0, 3))) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        collectXp(new AABB(water).inflate(8));

        boolean night = level.isNight() && level.getDayTime() % 24000 >= 12542 && level.getDayTime() % 24000 < 23460;
        check("night_xp" + (night ? "" : " (day)"), settings.night_xp && night ? 5 * settings.night_xp_multiplier : 5, spawnXp(EntityType.ZOMBIE, MobSpawnType.NATURAL, 250));
        check("natural_sculk_xp", settings.natural_sculk_xp ? 1 : 0, sculkXp(Blocks.SCULK.defaultBlockState(), stack(Items.DIAMOND_HOE, Enchantments.SILK_TOUCH, 1)));
        for (String recipe : new String[]{"experience_bottle", "netherite_scrap"}) {
            check("recipe " + recipe, settings.isRecipeOn(recipe.startsWith("exp") ? "xp_bottle_recipes" : "netherite_scrap_recipe"),
                    level.getRecipeManager().byKey(CommonClass.id(recipe)).isPresent());
        }

        check("recipe brewing", settings.xp_bottle_recipes, PotionBrewing.hasMix(PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), Potions.AWKWARD), new ItemStack(Items.SCULK)));

        int trims = 0;
        for (int i = 0; i < 400; i++) {
            if (com.astrazoey.indexed.MobGear.maybeTrim(new ItemStack(Items.IRON_HELMET), level.registryAccess(), level.getRandom()).getOrCreateTag().contains(ArmorTrim.TAG_TRIM_ID)) trims++;
        }
        check("varied_mob_gear", settings.varied_mob_gear && settings.armor_trim_chance > 0, trims > 0);
        check("higher_drop_chance", startup.higher_drop_chance ? startup.mob_drop_chance / 100F : 0.085F, headDropChance());
        ItemStack helmet = new ItemStack(Items.CHAINMAIL_HELMET);
        check("chainmail_bonus", startup.chainmail_bonus ? 3 : 2, armorPoints(helmet));
        check("blast_protection_change", settings.blast_protection_change, ProtectionEnchantment.getExplosionKnockbackAfterDampener(armored(Enchantments.BLAST_PROTECTION, 5), 1) == 1);
    }

    private static void section(String name, Runnable checks) {
        say("== " + name);
        try {
            checks.run();
        } catch (Exception e) {
            failures++;
            say("  FAIL exception: " + e);
            Constants.LOG.error("indexeddebug mechanics failed", e);
        }
    }

    private static void say(String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }

    private static void check(String label, Object expected, Object got) {
        boolean ok = expected.equals(got);
        if (!ok) {
            failures++;
        }
        say("  " + (ok ? "PASS " : "FAIL ") + label + ": " + got + (ok ? "" : " (expected " + expected + ")"));
    }

    private static ItemStack stack(Item item, Object... enchants) {
        ItemStack stack = new ItemStack(item);
        for (int i = 0; i < enchants.length; i += 2) {
            Enchants.add(stack, (Enchantment) enchants[i], (int) enchants[i + 1]);
        }
        return stack;
    }

    private static ItemStack damaged(ItemStack stack) {
        stack.setDamageValue(stack.getMaxDamage() - 1);
        return stack;
    }

    // ---------------------------------------------------------------- Anvil

    /** "cost/damage/pickup" of the anvil output, or "none". */
    private static String anvil(ItemStack left, ItemStack right) {
        FakePlayer player = FakePlayer.get(level);
        player.experienceLevel = 100;
        AnvilMenu menu = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.create(level, BlockPos.ZERO));
        menu.getSlot(0).set(left);
        menu.getSlot(1).set(right);
        menu.createResult();
        ItemStack result = menu.getSlot(2).getItem();
        return result.isEmpty() ? "none" : menu.getCost() + "/" + result.getDamageValue() + "/" + menu.getSlot(2).mayPickup(player);
    }

    private static void anvil() {
        check("book onto sword costs the output's total (V+II = 12+2)", "14/0/true",
                anvil(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5), stack(Items.ENCHANTED_BOOK, Enchantments.MOB_LOOTING, 2)));
        check("books add up (III+II = V = 12)", "12/0/true",
                anvil(stack(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 3), stack(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 2)));
        check("full gold sword is capped at 30", "30/0/true",
                anvil(stack(Items.GOLDEN_SWORD, Enchantments.SHARPNESS, 5, Enchantments.MOB_LOOTING, 5, Enchantments.UNBREAKING, 5),
                        stack(Items.ENCHANTED_BOOK, Enchantments.SMITE, 5)));
        check("curses are free", "1/0/true",
                anvil(stack(Items.IRON_SWORD), stack(Items.ENCHANTED_BOOK, Enchantments.VANISHING_CURSE, 1)));
        check("one diamond fully repairs, half the total (12+12 -> 12)", "12/0/true",
                anvil(damaged(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.MOB_LOOTING, 5)), new ItemStack(Items.DIAMOND)));
        check("unenchanted repair costs 1", "1/0/true", anvil(damaged(stack(Items.IRON_SWORD)), new ItemStack(Items.IRON_INGOT)));
        check("netherite + scrap", "1/0/true", anvil(damaged(stack(Items.NETHERITE_PICKAXE)), new ItemStack(Items.NETHERITE_SCRAP)));
        check("netherite + ingot", "none", anvil(damaged(stack(Items.NETHERITE_PICKAXE)), new ItemStack(Items.NETHERITE_INGOT)));
        check("trident + prismarine shard", "1/0/true", anvil(damaged(stack(Items.TRIDENT)), new ItemStack(Items.PRISMARINE_SHARD)));
        for (Item item : new Item[]{Items.BOW, Items.CROSSBOW, Items.FISHING_ROD}) {
            check(item + " + string", "1/0/true", anvil(damaged(stack(item)), new ItemStack(Items.STRING)));
        }
        check("Vitalis stays free", "0/0/true", anvil(damaged(stack(Items.IRON_SWORD)), new ItemStack(IndexedItems.VITALIS, 64)));
        check("Overcharged can't be repaired", "false", anvil(damaged(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.MOB_LOOTING, 5,
                Enchantments.SMITE, 5)), new ItemStack(Items.DIAMOND)).replaceAll(".*/", ""));
    }

    // ---------------------------------------------------------------- Repairing placed anvils

    private static void anvilBlock() {
        BlockPos pos = new BlockPos(0, 200, 0);
        FakePlayer player = FakePlayer.get(level);
        ItemStack iron = new ItemStack(Items.IRON_BLOCK, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, iron);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.DAMAGED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.WEST));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, hit);
        check("first block", Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.WEST), level.getBlockState(pos));
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, hit);
        check("second block", Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.WEST), level.getBlockState(pos));
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, hit);
        check("iron blocks left (undamaged anvil uses none)", 1, iron.getCount());
        level.removeBlock(pos, false);
        level.removeBlock(pos.below(), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    // ---------------------------------------------------------------- Enchanting table

    private static final BlockPos TABLE = new BlockPos(8, 200, 8);

    /** An enchanting table with the given number of bookshelves and full chiseled bookshelves around it. */
    static void placeTable(ServerLevel level, BlockPos table, int bookshelves, int chiseled, IntFunction<ItemStack> books) {
        level.setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
        int placed = 0;
        for (BlockPos offset : EnchantmentTableBlock.BOOKSHELF_OFFSETS) {
            if (Math.max(Math.abs(offset.getX()), Math.abs(offset.getZ())) != 3 || placed >= bookshelves + chiseled) {
                continue; // outermost ring only, so the space next to the table stays free
            }
            BlockPos pos = table.offset(offset);
            if (placed < bookshelves) {
                level.setBlockAndUpdate(pos, Blocks.BOOKSHELF.defaultBlockState());
            } else {
                level.setBlockAndUpdate(pos, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
                ChiseledBookShelfBlockEntity shelf = (ChiseledBookShelfBlockEntity) level.getBlockEntity(pos);
                for (int slot = 0; slot < 6; slot++) {
                    shelf.setItem(slot, books.apply((placed - bookshelves) * 6 + slot));
                }
            }
            placed++;
        }
    }

    static void clearTable(ServerLevel level, BlockPos table) {
        for (BlockPos pos : BlockPos.betweenClosed(table.offset(-3, 0, -3), table.offset(3, 2, 3))) {
            if (level.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity shelf) {
                shelf.clearContent();
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    private static List<EnchantingTableOffer> rolls(Item item, int count) {
        RandomSource random = RandomSource.create(99L);
        List<EnchantingTableOffer> offers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            offers.add(EnchantingTableOffer.roll(level, TABLE, new ItemStack(item), random));
        }
        return offers;
    }

    /** Everything the table gives for gear and both kinds of books, with the Enchanted effect's boost. */
    private static List<EnchantmentInstance> offered(int boost) {
        RandomSource random = RandomSource.create(5L);
        List<EnchantmentInstance> all = new ArrayList<>();
        for (Item item : new Item[]{Items.DIAMOND_SWORD, Items.BOOK, IndexedItems.GOLD_BOUND_BOOK}) {
            for (EnchantingTableOffer offer : rolls(item, 3000)) {
                all.addAll(EnchantingTableOffer.boost(new ItemStack(item), offer.enchantments(), boost, random));
            }
        }
        return all;
    }

    private static int highestLevel(int boost) {
        return offered(boost).stream().mapToInt(e -> e.level).max().orElse(0);
    }

    private static int level(ItemStack stack, Enchantment key) {
        return EnchantmentHelper.getEnchantments(stack).getOrDefault(key, 0);
    }

    private static boolean near(double expected, double got, double tolerance) {
        say(String.format("    measured %.3f, expected about %.3f", got, expected));
        return Math.abs(expected - got) <= tolerance;
    }

    private static void table() {
        placeTable(level, TABLE, 0, 0, i -> ItemStack.EMPTY);
        check("no shelves: always exactly one level I enchantment", true,
                rolls(Items.DIAMOND_SWORD, 2000).stream().allMatch(o -> o.enchantments().size() == 1 && o.enchantments().get(0).level == 1));

        placeTable(level, TABLE, 15, 0, i -> ItemStack.EMPTY);
        check("15 shelves: one enchantment, 10% per shelf", true, near(2.43, rolls(Items.BOW, 5000).stream()
                .filter(o -> EnchantingTableOffer.maxLevel(o.enchantments().get(0).enchantment) == 5)
                .mapToInt(o -> o.enchantments().get(0).level).average().orElse(0), 0.1));
        placeTable(level, TABLE, 30, 0, i -> ItemStack.EMPTY);
        check("30 shelves count as 15", true, near(2.43, rolls(Items.BOW, 5000).stream()
                .filter(o -> EnchantingTableOffer.maxLevel(o.enchantments().get(0).enchantment) == 5)
                .mapToInt(o -> o.enchantments().get(0).level).average().orElse(0), 0.1));
        clearTable(level, TABLE);

        // Level V needs a level V book, with and without the Enchanted effect
        placeTable(level, TABLE, 15, 0, i -> ItemStack.EMPTY);
        check("no books: highest level without/with the Enchanted effect", "4/4", highestLevel(0) + "/" + highestLevel(4));
        placeTable(level, TABLE, 15, 5, i -> stack(Items.ENCHANTED_BOOK, Enchantments.MOB_LOOTING, 4));
        check("level IV books: highest level without/with the Enchanted effect", "4/4", highestLevel(0) + "/" + highestLevel(4));
        placeTable(level, TABLE, 15, 5, i -> stack(Items.ENCHANTED_BOOK, Enchantments.MOB_LOOTING, 5));
        check("level V book: highest level without/with the Enchanted effect", "5/5", highestLevel(0) + "/" + highestLevel(4));
        for (Item book : new Item[]{Items.BOOK, IndexedItems.GOLD_BOUND_BOOK}) {
            List<EnchantingTableOffer> offers = rolls(book, 3000);
            check(book + " never copies from shelves: enchantments/copies/highest level", book == Items.BOOK ? "1/0/2" : "1/0/4",
                    offers.stream().mapToInt(o -> o.enchantments().size()).max().orElse(0) + "/" + offers.stream().mapToInt(o -> o.copies().size()).sum()
                            + "/" + offers.stream().flatMap(o -> o.enchantments().stream()).mapToInt(e -> e.level).max().orElse(0));
        }
        check("a Looting V book only gives V for Looting", true, offered(4).stream().filter(e -> e.level > 4).allMatch(e -> e.enchantment == Enchantments.MOB_LOOTING));
        clearTable(level, TABLE);

        // Two books that can be copied to a sword (Mending limited to II), one that can't
        placeTable(level, TABLE, 15, 5, i -> i % 3 == 0 ? stack(Items.ENCHANTED_BOOK, Enchantments.MENDING, 5)
                : i % 3 == 1 ? stack(Items.ENCHANTED_BOOK, Enchantments.MOB_LOOTING, 5) : stack(Items.ENCHANTED_BOOK, Enchantments.POWER_ARROWS, 5));
        List<EnchantingTableOffer> offers = rolls(Items.DIAMOND_SWORD, 2000);
        check("copies Looting V", true, offers.stream().anyMatch(o -> o.enchantments().stream().anyMatch(e -> e.enchantment == Enchantments.MOB_LOOTING && e.level == 5)));
        check("copied Mending stays II", 2, offers.stream().flatMap(o -> o.enchantments().stream()).filter(e -> e.enchantment == Enchantments.MENDING)
                .mapToInt(e -> e.level).max().orElse(0));
        check("never copies Power to a sword", true, offers.stream().flatMap(o -> o.enchantments().stream()).noneMatch(e -> e.enchantment == Enchantments.POWER_ARROWS));
        check("no enchantment twice", true, offers.stream().allMatch(o -> o.enchantments().stream().map(e -> e.enchantment).distinct().count() == o.enchantments().size()));

        clickButtons();
        clearTable(level, TABLE);

        // Wear: one copied Looting II book loses a level 35% of the time, then disappears
        placeTable(level, TABLE, 0, 1, i -> i == 0 ? stack(Items.ENCHANTED_BOOK, Enchantments.MOB_LOOTING, 2) : ItemStack.EMPTY);
        BlockPos shelfPos = BlockPos.betweenClosedStream(TABLE.offset(-3, 0, -3), TABLE.offset(3, 2, 3)).map(BlockPos::immutable)
                .filter(p -> level.getBlockState(p).is(Blocks.CHISELED_BOOKSHELF)).findFirst().orElseThrow();
        ChiseledBookShelfBlockEntity shelf = (ChiseledBookShelfBlockEntity) level.getBlockEntity(shelfPos);
        EnchantingTableOffer copied = new EnchantingTableOffer(List.of(), List.of(new EnchantingTableOffer.Copy(shelfPos, 0, Enchantments.MOB_LOOTING, 2)));
        RandomSource random = RandomSource.create(7L);
        int uses = 0;
        for (int i = 0; i < 1000; i++) {
            shelf.setItem(0, stack(Items.ENCHANTED_BOOK, Enchantments.MOB_LOOTING, 2));
            while (!shelf.getItem(0).isEmpty()) {
                copied.wearBooks(level, random);
                uses++;
            }
        }
        check("a level II book lasts 2 / 35% uses, then disappears", true, near(2 / 0.35, uses / 1000.0, 0.4));
        check("its slot looks empty", false, level.getBlockState(shelfPos).getValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(0)));
        clearTable(level, TABLE);
    }

    private static void clickButtons() {
        FakePlayer player = FakePlayer.get(level);
        for (Item item : new Item[]{Items.DIAMOND_SWORD, Items.BOOK, IndexedItems.GOLD_BOUND_BOOK}) {
            boolean paid = true, matches = true, marked = true, refusedWhenPoor = true;
            for (int i = 0; i < 200; i++) {
                EnchantmentMenu menu = new EnchantmentMenu(1, player.getInventory(), ContainerLevelAccess.create(level, TABLE));
                menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 64));
                menu.getSlot(0).set(new ItemStack(item));
                int button = i % 3;
                int required = menu.costs[button];
                int price = Enchants.ceilDiv(required, 10);
                int clue = menu.levelClue[button];
                var clueEnchantment = BuiltInRegistries.ENCHANTMENT.byId(menu.enchantClue[button]);

                player.experienceLevel = required - 1;
                refusedWhenPoor &= !menu.clickMenuButton(player, button);
                player.experienceLevel = required;
                menu.clickMenuButton(player, button);
                ItemStack result = menu.getSlot(0).getItem();
                paid &= player.experienceLevel == required - price && menu.getSlot(1).getItem().getCount() == 64 - price;
                matches &= EnchantmentHelper.getEnchantments(result).getOrDefault(clueEnchantment, 0) == clue
                        && Math.max(1, EnchantCosts.total(result)) == required;
                marked &= Enchants.isTableBook(result) == (item == Items.BOOK);
                menu.getSlot(0).set(ItemStack.EMPTY);
                menu.getSlot(1).set(ItemStack.EMPTY);
            }
            check(item + " refused below the required levels", true, refusedWhenPoor);
            check(item + " costs a tenth in levels and lapis", true, paid);
            check(item + " gets what the button showed, priced by its total", true, matches);
            check(item + " table book mark only on plain books", true, marked);
        }
    }

    private static void dntCopies() {
        var enchantments = BuiltInRegistries.ENCHANTMENT.stream().filter(IndexedEnchantmentTags::isShelfOnly).toList();
        say("  D&T and other modded enchantments: " + enchantments.size());
        for (var enchantment : enchantments) {
            String name = BuiltInRegistries.ENCHANTMENT.getKey(enchantment).getPath();
            int max = enchantment.getMaxLevel();
            ItemStack source = new ItemStack(Items.ENCHANTED_BOOK);
            Enchants.add(source, enchantment, max);
            Item gear = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream()
                    .filter(item -> new ItemStack(item).isEnchantable() && enchantment.canEnchant(new ItemStack(item))).findFirst().orElse(null);
            StringBuilder got = new StringBuilder();
            for (Item item : new Item[]{gear, Items.BOOK, IndexedItems.GOLD_BOUND_BOOK}) {
                placeTable(level, TABLE, 15, 5, i -> source.copy());
                got.append(item == null ? "no gear" : rolls(item, 300).stream().flatMap(o -> o.enchantments().stream())
                        .filter(e -> e.enchantment.equals(enchantment)).mapToInt(e -> e.level).max().orElse(0)).append(' ');
            }
            // Elytra can only roll Unbreaking, which D&T doesn't allow together with Wax Wings
            int onGear = gear == Items.ELYTRA ? 0 : max;
            check(name + " copied to " + gear + "/book/Gilded Book", (gear == null ? "no gear" : onGear) + " 0 0", got.toString().trim());

            // Every use costs a level, until the book is gone
            BlockPos shelfPos = BlockPos.betweenClosedStream(TABLE.offset(-3, 0, -3), TABLE.offset(3, 2, 3)).map(BlockPos::immutable)
                    .filter(p -> level.getBlockState(p).is(Blocks.CHISELED_BOOKSHELF)).findFirst().orElseThrow();
            var shelf = (ChiseledBookShelfBlockEntity) level.getBlockEntity(shelfPos);
            shelf.setItem(0, source.copy());
            var offer = new EnchantingTableOffer(List.of(), List.of(new EnchantingTableOffer.Copy(shelfPos, 0, enchantment, max)));
            int uses = 0;
            for (; !shelf.getItem(0).isEmpty() && uses < 50; uses++) offer.wearBooks(level, RandomSource.create(uses));
            check(name + " book uses", max, uses);
        }
        clearTable(level, TABLE);
    }

    private static void tableBooks() {
        ItemStack weak = stack(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 3);
        Enchants.markTableBook(weak);
        check("table III + table III stays III", "5/0/true", anvil(weak.copy(), weak.copy()));
        check("sword II + table III = III, not V", "5/0/true", anvil(stack(Items.IRON_SWORD, Enchantments.SHARPNESS, 2), weak.copy()));
        check("sword III + table III stays III", "5/0/true", anvil(stack(Items.IRON_SWORD, Enchantments.SHARPNESS, 3), weak.copy()));
        check("halved plain book levels stay at II or below", true, rolls(Items.BOOK, 500).stream().flatMap(o -> o.enchantments().stream()).allMatch(e -> e.level <= 2));
    }

    // ---------------------------------------------------------------- Villagers (needs chunk 0 0 loaded: /forceload add 0 0)

    /** Levels a villager up to master and returns the enchanted books it offers at each level. */
    private static List<List<ItemStack>> books(Villager villager) {
        List<List<ItemStack>> books = new ArrayList<>();
        try {
            var updateTrades = Villager.class.getDeclaredMethod("updateTrades");
            updateTrades.setAccessible(true);
            for (int l = 1; l <= 5; l++) {
                int before = l == 1 ? 0 : villager.getOffers().size();
                villager.setVillagerData(villager.getVillagerData().setLevel(l));
                if (l == 1) villager.getOffers(); else updateTrades.invoke(villager);
                books.add(villager.getOffers().subList(before, villager.getOffers().size()).stream()
                        .filter(o -> o.getResult().is(Items.ENCHANTED_BOOK) && o.getMaxUses() == 3).map(MerchantOffer::getResult).toList());
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return books;
    }

    private static Villager villager(VillagerType type, VillagerProfession profession) {
        Villager villager = new Villager(EntityType.VILLAGER, level);
        villager.setPos(8.5, 200, 8.5);
        villager.setNoAi(true);
        villager.setVillagerData(villager.getVillagerData().setType(type).setProfession(profession));
        return villager;
    }

    private static void villagerBooks() {
        var types = List.of(VillagerType.DESERT, VillagerType.JUNGLE, VillagerType.PLAINS, VillagerType.SAVANNA, VillagerType.SNOW, VillagerType.SWAMP, VillagerType.TAIGA);
        for (VillagerType type : types) {
            boolean none = true, biome = true, levels = true, random = true;
            int two = 0, four = 0, five = 0;
            for (int i = 0; i < 150; i++) {
                List<List<ItemStack>> books = books(villager(type, VillagerProfession.LIBRARIAN));
                none &= books.get(0).isEmpty() && books.get(2).isEmpty();
                two += books.get(1).size();
                four += books.get(3).size();
                five += books.get(4).size();
                for (int l : new int[]{1, 3, 4}) {
                    for (ItemStack book : books.get(l)) {
                        var e = EnchantmentHelper.getEnchantments(book).entrySet().iterator().next();
                        int max = l == 1 ? 1 : l == 3 ? 2 : 3;
                        levels &= e.getValue() <= max && e.getValue() >= Math.min(l == 4 ? 2 : 1, e.getKey().getMaxLevel());
                        if (l == 3) random &= e.getKey() != Enchantments.SOUL_SPEED && e.getKey() != Enchantments.SWIFT_SNEAK && !IndexedEnchantmentTags.isLootOnly(e.getKey());
                        else biome &= Enchants.is(e.getKey(), IndexedEnchantmentTags.biomeTrades(com.astrazoey.indexed.BiomeVillagers.name(type)));
                    }
                }
            }
            String name = com.astrazoey.indexed.BiomeVillagers.name(type);
            say("  " + name + " books of 150 librarians: level 2 " + two + ", level 4 " + four + ", level 5 " + five);
            check(name + ": books only at levels 2, 4, 5, always at 5", true, none && two > 75 && two < 125 && four > 50 && four < 100 && five == 150);
            check(name + ": biome books and level ranges", true, biome && levels && random);
        }

        List<Villager> masters = new ArrayList<>();
        List<Enchantment> finals = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Villager master = villager(VillagerType.SWAMP, VillagerProfession.LIBRARIAN);
            finals.add(EnchantmentHelper.getEnchantments(books(master).get(4).get(0)).keySet().iterator().next());
            level.addFreshEntity(master);
            masters.add(master);
        }
        masters.forEach(Villager::discard);
        check("5 swamp masters nearby sell all 5 swamp books, a 6th still gets one", 5L, finals.subList(0, 5).stream().distinct().count());

        int fishing = 0;
        boolean right = true;
        for (int i = 0; i < 150; i++) {
            List<List<ItemStack>> books = books(villager(VillagerType.PLAINS, VillagerProfession.FISHERMAN));
            right &= books.subList(0, 4).stream().allMatch(List::isEmpty) && books.get(4).stream().allMatch(b -> {
                var e = EnchantmentHelper.getEnchantments(b).entrySet().iterator().next();
                return (e.getKey() == Enchantments.FISHING_SPEED || e.getKey() == Enchantments.FISHING_LUCK) && e.getValue() >= 2 && e.getValue() <= 3;
            });
            fishing += books.get(4).size();
        }
        say("  master fishermen with a book: " + fishing + " of 150");
        check("fishermen: Lure or Luck of the Sea II-III, masters only", true, right && fishing > 75 && fishing < 125);
    }

    // ---------------------------------------------------------------- Structures

    private static void structureBooks() {
        LootParams chest = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        int all = Enchants.onRandomLoot().size();
        StructureBooks.THEMES.entrySet().stream().sorted(java.util.Map.Entry.comparingByValue()).forEach(entry -> {
            var table = level.getServer().getLootData().getLootTable(entry.getKey());
            var themeTag = StructureBooks.tag(entry.getValue());
            long random = Enchants.in(themeTag).stream().filter(Enchantment::isDiscoverable).count();
            int books = 0, themed = 0, chests = 0;
            for (; chests < 6000 && books < 1500; chests++) {
                for (ItemStack stack : table.getRandomItems(chest, chests + 1L)) {
                    if (!stack.is(Items.ENCHANTED_BOOK)) continue;
                    books++;
                    var enchantments = EnchantmentHelper.getEnchantments(stack).keySet();
                    if (enchantments.size() == 1 && Enchants.is(enchantments.iterator().next(), themeTag)) themed++;
                }
            }
            double own = StructureBooks.themedChance(entry.getValue());
            double expected = own + (1 - own) * random / all;
            say(String.format("  %s %s: %d books in %d chests, themed %.2f (expected %.2f)", entry.getValue(), entry.getKey().getPath(),
                    books, chests, themed / (double) Math.max(1, books), expected));
            if (books >= 300) { // too few books to measure otherwise
                check(entry.getValue() + " split", true, Math.abs(themed / (double) books - expected) < 0.08);
            }
        });
    }

    private static void structures() {
        BoundingBox everywhere = BoundingBox.infinite();
        var generator = level.getChunkSource().getGenerator();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BoundingBox box = BoundingBox.orientBox(8, 220, 8, -4, -1, 0, 14, 11, 15, direction);
            var library = new StrongholdPieces.Library(0, RandomSource.create(5L), box, direction);
            library.postProcess(level, level.structureManager(), generator, RandomSource.create(5L), everywhere, new ChunkPos(0, 0), BlockPos.ZERO);
            int obsidian = 0, shelves = 0, books = 0;
            boolean occupied = true, facesObsidian = true, low = true;
            BlockPos obsidianPos = BlockPos.betweenClosedStream(box).filter(p -> level.getBlockState(p).is(Blocks.OBSIDIAN)).map(BlockPos::immutable).findFirst().orElse(BlockPos.ZERO);
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                var state = level.getBlockState(pos);
                if (state.is(Blocks.OBSIDIAN)) obsidian++;
                if (level.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity shelf) {
                    shelves++;
                    facesObsidian &= pos.relative(state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING), 2).below().equals(obsidianPos);
                    for (int slot = 0; slot < 6; slot++) {
                        ItemStack book = shelf.getItem(slot);
                        occupied &= state.getValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(slot)) != book.isEmpty();
                        if (!book.isEmpty()) books++;
                        low &= EnchantmentHelper.getEnchantments(book).entrySet().stream().allMatch(e -> e.getValue() <= 2);
                    }
                }
            }
            check("library facing " + direction + ": obsidian/chiseled shelves/books", "1/2/3", obsidian + "/" + shelves + "/" + books);
            check("library facing " + direction + ": shelves face the obsidian, books visible and low level", true, occupied && facesObsidian && low);
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (level.getBlockEntity(pos) instanceof net.minecraft.world.Clearable clearable) clearable.clearContent();
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
            }
        }

        new SwampHutPiece(RandomSource.create(3L), 0, 0).postProcess(level, level.structureManager(), generator, RandomSource.create(3L), everywhere, new ChunkPos(0, 0), BlockPos.ZERO);
        BlockPos chest = BlockPos.betweenClosedStream(-2, level.getMinBuildHeight(), -2, 12, level.getMaxBuildHeight() - 1, 12).filter(p -> level.getBlockState(p).is(Blocks.CHEST)).map(BlockPos::immutable).findFirst().orElse(null);
        check("swamp hut has a chest with its own loot", CommonClass.SWAMP_HUT_CHEST, chest != null && level.getBlockEntity(chest) instanceof ChestBlockEntity c ? new net.minecraft.resources.ResourceLocation(c.saveWithoutMetadata().getString("LootTable")) : null);
        check("chest next to the crafting table", true, chest != null && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> level.getBlockState(chest.relative(d)).is(Blocks.CRAFTING_TABLE)));
    }

    // ---------------------------------------------------------------- XP

    /** Equal orbs sometimes merge into one, which then holds several times its value. */
    /** Real catches with a fake player, in a small box high up whose biome is changed and put back. */
    private static void fishing() {
        BlockPos pos = new BlockPos(8, 250, 8);
        String before = level.getBiome(pos).unwrapKey().orElseThrow().location().toString();
        FakePlayer player = FakePlayer.get(level);
        player.setPos(Vec3.atCenterOf(pos));
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.FISHING_ROD));
        player.removeAllEffects();
        AABB area = new AABB(pos).inflate(6);
        // Rolls of seeds in a row are too alike to measure with
        var seeds = net.minecraft.util.RandomSource.create(26);
        try {
            String[][] biomes = {{"desert", "desert"}, {"jungle", "jungle"}, {"plains", "plains"}, {"savanna", "savanna"}, {"snowy_plains", "snow"},
                    {"swamp", "swamp"}, {"taiga", "taiga"}, {"ocean", "sea"}, {"river", "sea"}, {"beach", "sea"}};
            for (String[] biome : biomes) {
                setBiome(pos, "minecraft:" + biome[0]);
                String name = Fishing.biome(level.getBiome(pos));
                check(biome[0] + " counts as", biome[1], name);
                FishingHook hook = hook(player, pos, 0);
                var tag = IndexedEnchantmentTags.fishing(name);
                int books = 0, own = 0, finds = 0, highest = 0, n = 4000;
                var findTable = lootTable("indexed:gameplay/fishing/biome/" + name);
                var findItems = new java.util.HashSet<Item>();
                for (int i = 0; i < 400; i++) findTable.getRandomItems(hookParams(hook, 0), seeds.nextLong()).forEach(s -> findItems.add(s.getItem()));
                findItems.remove(Items.NAUTILUS_SHELL); // also normal treasure
                var treasure = lootTable("indexed:gameplay/fishing/treasure");
                for (int i = 0; i < n; i++) {
                    for (ItemStack stack : treasure.getRandomItems(hookParams(hook, 0), seeds.nextLong())) {
                        if (findItems.contains(stack.getItem())) finds++;
                        if (!stack.is(Items.ENCHANTED_BOOK)) continue;
                        books++;
                        var enchantments = EnchantmentHelper.getEnchantments(stack);
                        for (var e : enchantments.entrySet()) {
                            if (Enchants.is(e.getKey(), tag)) own++;
                            highest = Math.max(highest, e.getValue());
                        }
                    }
                }
                var random = Enchants.onRandomLoot().stream().filter(e -> !IndexedEnchantmentTags.isLootOnly(e)).toList();
                double expected = 0.5 + 0.5 * random.stream().filter(e -> Enchants.is(e, tag)).count() / random.size();
                say(String.format("  %s treasure: books %.2f, own list %.2f (expected %.2f), finds %.2f %s", biome[0], books / (double) n, own / (double) books, expected, finds / (double) n, findItems));
                check(biome[0] + " books and finds", true, Math.abs(books / (double) n - 0.25) < 0.03 && Math.abs(own / (double) books - expected) < 0.06
                        && finds / (double) n > (name.equals("sea") ? 0.14 : 0.31) && finds / (double) n < 0.39 && highest == 2);
                hook.discard();
            }

            // Power: glow ink (3) + Luck II (2), and the moon when it is full
            setBiome(pos, "minecraft:ocean");
            FishingHook hook = hook(player, pos, 5);
            boolean rain = level.isRainingAt(pos.above());
            float moon = Fishing.power(hook);
            check("moon power is 0 or 1, never by day", true, moon == 0 || moon == 1 && level.isNight());
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, 2000, 4));
            check("Luck V counts for 2", 2F + moon, Fishing.power(hook));
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.GLOW_INK_SAC, 3));
            float power = 5 + moon;
            check("best bait", power, Fishing.power(hook));
            check("sea luck V, rain " + rain, rain ? 7 : 5, Fishing.seaLuck(hook, player, 5));
            player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 2000));
            check("sea luck V with Conduit Power, rain " + rain, rain ? 8 : 7, Fishing.seaLuck(hook, player, 5));

            int highest = 0;
            for (int i = 0; i < 2000; i++) {
                for (ItemStack stack : lootTable("indexed:gameplay/fishing/treasure").getRandomItems(hookParams(hook, 0), seeds.nextLong())) {
                    if (stack.is(Items.ENCHANTED_BOOK)) highest = Math.max(highest, EnchantmentHelper.getEnchantments(stack).entrySet().iterator().next().getValue());
                }
            }
            check("highest book at power " + power, Fishing.maxBookLevel(power), highest);

            // Shares of the four groups, told apart by their weights: treasure and mid-tier need open water
            shares(hook, 0, 70, 15, 10, 5);
            shares(hook, 14, 56, 1, 38, 33);

            // Real catches
            hook.discard();
            for (GameType mode : new GameType[]{GameType.SURVIVAL, GameType.CREATIVE}) {
                player.setGameMode(mode);
                player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.FISHING_ROD));
                player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SLIME_BALL, 3));
                FishingHook real = hook(player, pos, 0);
                var nibble = FishingHook.class.getDeclaredField("nibble");
                nibble.setAccessible(true);
                nibble.setInt(real, 20);
                level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
                real.retrieve(player.getMainHandItem());
                check(mode + " catch", "1 item, 2 bait".replace("2", mode == GameType.SURVIVAL ? "2" : "3"),
                        level.getEntitiesOfClass(ItemEntity.class, area).size() + " item, " + player.getOffhandItem().getCount() + " bait");
                real.discard();
                FishingHook empty = hook(player, pos, 0);
                int had = player.getOffhandItem().getCount();
                empty.retrieve(player.getMainHandItem());
                check(mode + " reeling in without a bite uses no bait", had, player.getOffhandItem().getCount());
                empty.discard();
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        } finally {
            setBiome(pos, before);
            level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
            level.getEntitiesOfClass(ExperienceOrb.class, area).forEach(ExperienceOrb::discard);
            player.setGameMode(GameType.SURVIVAL);
            player.removeAllEffects();
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    /** Vanilla's biomes keep vanilla's villagers; with Terralith (or others) installed, its biomes get fitting villagers, trades and catches. */
    private static void biomes() {
        java.util.Map<?, ?> vanilla;
        try {
            var field = VillagerType.class.getDeclaredField("BY_BIOME");
            field.setAccessible(true);
            vanilla = (java.util.Map<?, ?>) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        int changed = 0;
        java.util.Map<String, List<String>> modded = new java.util.TreeMap<>();
        for (var biome : level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList()) {
            var type = VillagerType.byBiome(biome);
            if (biome.key().location().getNamespace().equals("minecraft")) {
                Object before = vanilla.get(biome.key());
                if (type != (before == null ? VillagerType.PLAINS : before)) changed++;
            } else {
                modded.computeIfAbsent(Fishing.biome(biome), k -> new ArrayList<>()).add(biome.key().location().getPath() + (Fishing.biome(biome).equals("sea") ? "=" + com.astrazoey.indexed.BiomeVillagers.name(type) : ""));
            }
        }
        check("vanilla biomes with another villager than before", 0, changed);
        modded.forEach((group, names) -> say("  modded " + group + " " + names.size() + ": " + names));
        // Everything other mods put into vanilla's lists can be fished
        BlockPos water = new BlockPos(8, 250, 8);
        FakePlayer angler = FakePlayer.get(level);
        angler.setPos(Vec3.atCenterOf(water));
        angler.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.FISHING_ROD));
        FishingHook hook = hook(angler, water, 0);
        var seeds = net.minecraft.util.RandomSource.create(27);
        for (String group : new String[]{"junk", "treasure"}) {
            var missing = new java.util.HashSet<Item>();
            for (int i = 0; i < 3000; i++) lootTable("minecraft:gameplay/fishing/" + group).getRandomItems(hookParams(hook, 0), seeds.nextLong()).forEach(s -> missing.add(s.getItem()));
            say("  vanilla " + group + " list: " + missing.size() + " items, added by the test pack: " + missing.contains(Items.SPONGE));
            for (int i = 0; i < 60000; i++) lootTable("indexed:gameplay/fishing").getRandomItems(hookParams(hook, 0), seeds.nextLong()).forEach(s -> missing.remove(s.getItem()));
            check("vanilla " + group + " that can't be fished", "[]", missing.toString());
        }
        hook.discard();
        if (modded.values().stream().noneMatch(names -> names.contains("desert_canyon"))) {
            return;
        }
        BlockPos pos = new BlockPos(8, 200, 8);
        for (String[] expected : new String[][]{{"desert_canyon", "desert"}, {"amethyst_rainforest", "jungle"}, {"orchid_swamp", "swamp"}, {"alpine_grove", "snow"}, {"lavender_valley", "plains"}}) {
            setBiome(pos, "terralith:" + expected[0]);
            Villager villager = new Villager(EntityType.VILLAGER, level);
            villager.setPos(8.5, 200, 8.5);
            villager.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.COMMAND, null, null);
            check("villager spawned in " + expected[0], expected[1], villager.getVillagerData().getType().toString());
            check("fishing in " + expected[0], expected[1], Fishing.biome(level.getBiome(pos)));
            var sold = IndexedEnchantmentTags.biomeTrades(expected[1]);
            int books = 0, fitting = 0;
            for (int i = 0; i < 40; i++) {
                Villager librarian = villager(villager.getVillagerData().getType(), VillagerProfession.LIBRARIAN);
                for (ItemStack book : books(librarian).get(1)) {
                    books++;
                    if (EnchantmentHelper.getEnchantments(book).keySet().stream().allMatch(e -> Enchants.is(e, sold))) fitting++;
                }
            }
            check("its librarians sell " + expected[1] + " books", true, books > 0 && fitting == books);
        }
        setBiome(pos, "minecraft:plains");
    }

    /** Modded enchantments come from shelf books and librarians, modded gear has slots. */
    private static void otherMods() {
        dntCopies();
        placeTable(level, TABLE, 15, 0, i -> ItemStack.EMPTY);
        int modded = 0;
        for (Item item : new Item[]{Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_BOOTS, Items.BOW, Items.BOOK, IndexedItems.GOLD_BOUND_BOOK}) {
            modded += (int) rolls(item, 500).stream().flatMap(o -> o.enchantments().stream()).filter(e -> IndexedEnchantmentTags.isShelfOnly(e.enchantment)).count();
        }
        clearTable(level, TABLE);
        check("modded enchantments the table rolls without a book", 0, modded);

        var tradeable = BuiltInRegistries.ENCHANTMENT.stream().filter(e -> IndexedEnchantmentTags.isShelfOnly(e) && !IndexedEnchantmentTags.isLootOnly(e)
                && e.isTradeable()).map(e -> BuiltInRegistries.ENCHANTMENT.getKey(e).getPath()).collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
        var unsold = new java.util.TreeSet<>(tradeable);
        boolean lootOnly = false;
        for (int i = 0; i < 3000 && (i < 300 || !unsold.isEmpty()); i++) {
            for (ItemStack book : books(villager(VillagerType.PLAINS, VillagerProfession.LIBRARIAN)).get(3)) {
                for (var e : EnchantmentHelper.getEnchantments(book).keySet()) {
                    unsold.remove(BuiltInRegistries.ENCHANTMENT.getKey(e).getPath());
                    lootOnly |= IndexedEnchantmentTags.isLootOnly(e);
                }
            }
        }
        check(tradeable.size() + " tradeable modded enchantments, never sold", "[]", unsold.toString());
        check("librarians sell loot-only books", false, lootOnly);

        StringBuilder slots = new StringBuilder();
        boolean capped = true;
        for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            String mod = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace();
            var type = com.astrazoey.indexed.MaxEnchantingSlots.getEnchantType(stack);
            if (mod.equals("minecraft") || mod.equals("indexed")) {
                if (!stack.isDamageableItem()) capped &= type == null;
            } else if (stack.isDamageableItem()) {
                capped &= type != null && type.getMaxEnchantingSlots() >= 5;
                slots.append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath()).append(' ').append(type == null ? "none" : type.getMaxEnchantingSlots()).append(", ");
            }
        }
        say("  slots of modded gear: " + slots);
        check("all modded gear has slots, other vanilla items none", true, capped);
    }

    private static void setBiome(BlockPos pos, String id) {
        BlockPos from = pos.offset(-4, -2, -4), to = pos.offset(3, 5, 3);
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withSuppressedOutput(), String.format("fillbiome %d %d %d %d %d %d %s",
                from.getX(), from.getY(), from.getZ(), to.getX(), to.getY(), to.getZ(), id));
    }

    private static FishingHook hook(FakePlayer player, BlockPos pos, int seaLuck) {
        FishingHook hook = new FishingHook(player, level, seaLuck, 0);
        hook.setPos(Vec3.atCenterOf(pos));
        return hook;
    }

    private static LootParams hookParams(FishingHook hook, float luck) {
        return new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, hook.position()).withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .withParameter(LootContextParams.THIS_ENTITY, hook).withLuck(luck).create(LootContextParamSets.FISHING);
    }

    private static net.minecraft.world.level.storage.loot.LootTable lootTable(String id) {
        return level.getServer().getLootData().getLootTable(new net.minecraft.resources.ResourceLocation(id));
    }

    /** Fish and junk have items of their own, so their shares show in the whole table. */
    private static void shares(FishingHook hook, float luck, int fish, int junk, int mid, int treasure) {
        int n = 10000, fishes = 0, mids = 0;
        var seeds = net.minecraft.util.RandomSource.create(26);
        for (int i = 0; i < n; i++) {
            for (ItemStack stack : lootTable("indexed:gameplay/fishing").getRandomItems(hookParams(hook, luck), seeds.nextLong())) {
                if (stack.is(net.minecraft.tags.ItemTags.FISHES)) fishes++;
                if (stack.is(Items.CLAY_BALL) || stack.is(Items.INK_SAC) || stack.is(Items.EXPERIENCE_BOTTLE)) mids++; // 47 of 100 mid-tier catches
            }
        }
        double total = fish + junk + mid + treasure;
        say(String.format("  luck %.0f: fish %.3f (expected %.3f), mid-tier %.3f (expected %.3f)", luck, fishes / (double) n, fish / total, mids / (double) n / 0.47, mid / total));
        check("shares at luck " + luck, true, Math.abs(fishes / (double) n - fish / total) < 0.02 && Math.abs(mids / (double) n / 0.47 - mid / total) < 0.03);
    }

    private static int collectXp(AABB area) {
        try {
            var count = ExperienceOrb.class.getDeclaredField("count");
            count.setAccessible(true);
            int xp = 0;
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, area)) {
                xp += orb.getValue() * count.getInt(orb);
                orb.discard();
            }
            return xp;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int sculkXp(net.minecraft.world.level.block.state.BlockState state, ItemStack tool) {
        BlockPos pos = new BlockPos(8, 230, 8);
        var area = new AABB(pos).inflate(3);
        level.getEntitiesOfClass(ExperienceOrb.class, area).forEach(Entity::discard);
        state.spawnAfterBreak(level, pos, tool, true);
        int xp = collectXp(area);
        return xp;
    }

    private static void sculk() {
        ItemStack silk = stack(Items.DIAMOND_HOE, Enchantments.SILK_TOUCH, 1), hoe = new ItemStack(Items.DIAMOND_HOE);
        var natural = Blocks.SCULK.defaultBlockState();
        BlockPos pos = new BlockPos(8, 226, 8);
        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        ItemStack sculk = new ItemStack(Items.SCULK);
        sculk.useOn(new UseOnContext(level, FakePlayer.get(level), InteractionHand.MAIN_HAND, sculk, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        var placed = level.getBlockState(pos.above());
        check("natural sculk XP without/with Silk Touch", "1/1", sculkXp(natural, hoe) + "/" + sculkXp(natural, silk));
        check("placed sculk is sculk", true, placed.is(Blocks.SCULK));
        check("placed sculk XP without/with Silk Touch", "0/0", sculkXp(placed, hoe) + "/" + sculkXp(placed, silk));
        var saved = new net.minecraft.nbt.CompoundTag();
        saved.putString("Name", "minecraft:sculk");
        check("sculk saved before this change counts as natural", natural, net.minecraft.world.level.block.state.BlockState.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, saved).getOrThrow(false, Constants.LOG::error));
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());

        List<ItemStack> grid = new ArrayList<>(java.util.Collections.nCopies(8, new ItemStack(Items.SCULK)));
        grid.add(new ItemStack(Items.GLASS_BOTTLE));
        var crafting = new net.minecraft.world.inventory.TransientCraftingContainer(new AnvilMenu(0, FakePlayer.get(level).getInventory()), 3, 3);
        for (int i = 0; i < 9; i++) crafting.setItem(i, grid.get(i));
        check("8 sculk + glass bottle", "1 experience_bottle", level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, level).map(r -> r.assemble(crafting, level.registryAccess()).toString()).orElse("nothing"));
        for (Item bottle : new Item[]{Items.SPLASH_POTION, Items.POTION}) {
            ItemStack potion = PotionUtils.setPotion(new ItemStack(bottle), Potions.AWKWARD);
            ItemStack reagent = new ItemStack(Items.SCULK);
            check("sculk brewed into awkward " + bottle, bottle == Items.SPLASH_POTION ? "1 experience_bottle" : "nothing",
                    PotionBrewing.hasMix(potion, reagent) ? PotionBrewing.mix(reagent, potion).toString() : "nothing");
        }
    }

    private static int spawnXp(net.minecraft.world.entity.EntityType<? extends Mob> type, MobSpawnType reason, int y) {
        Mob mob = type.create(level);
        mob.moveTo(8.5, y, 8.5, 0, 0);
        mob.finalizeSpawn(level, new DifficultyInstance(Difficulty.EASY, 0, 0, 0), reason, null, null);
        if (mob instanceof net.minecraft.world.entity.monster.Zombie zombie) zombie.setBaby(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) mob.setItemSlot(slot, ItemStack.EMPTY);
        int xp = killXp(mob);
        mob.discard();
        return xp;
    }

    /** The night bonus is added when the orbs drop. */
    private static int killXp(Mob mob) {
        AABB area = mob.getBoundingBox().inflate(3);
        level.getEntitiesOfClass(ExperienceOrb.class, area).forEach(Entity::discard);
        mob.setLastHurtByPlayer(FakePlayer.get(level));
        try {
            var hurtTime = net.minecraft.world.entity.LivingEntity.class.getDeclaredField("lastHurtByPlayerTime");
            hurtTime.setAccessible(true);
            hurtTime.setInt(mob, 100);
            var drop = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("dropExperience");
            drop.setAccessible(true);
            drop.invoke(mob);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return collectXp(area);
    }

    /** Uses the world's own time: run it at night, by day and in a daytime thunderstorm. */
    private static void nightXp() {
        boolean night = level.getDayTime() % 24000 >= 12542 && level.getDayTime() % 24000 < 23460 && level.isNight();
        say("  night: " + night + ", dark outside: " + level.isNight() + ", thundering: " + level.isThundering());
        check("zombie under the sky", night ? 10 : 5, spawnXp(EntityType.ZOMBIE, MobSpawnType.NATURAL, 250));
        check("zombie in a cave", 5, spawnXp(EntityType.ZOMBIE, MobSpawnType.NATURAL, level.getMinBuildHeight() + 1));
        check("zombie from a spawner", 5, spawnXp(EntityType.ZOMBIE, MobSpawnType.SPAWNER, 250));
    }

    /** "damage/XP" after grinding, with the menu a player would use. */
    private static String grind(ItemStack top, ItemStack bottom) {
        var player = FakePlayer.get(level);
        player.setPos(8.5, 230, 8.5);
        BlockPos pos = new BlockPos(8, 230, 8);
        var area = new AABB(pos).inflate(3);
        level.getEntitiesOfClass(ExperienceOrb.class, area).forEach(Entity::discard);
        var menu = new net.minecraft.world.inventory.GrindstoneMenu(0, player.getInventory(), ContainerLevelAccess.create(level, pos));
        menu.getSlot(0).set(top);
        menu.getSlot(1).set(bottom);
        ItemStack result = menu.getSlot(2).getItem().copy();
        if (result.isEmpty()) return "none";
        menu.getSlot(2).onTake(player, result);
        int xp = collectXp(area);
        return result.getDamageValue() + "/" + xp + ((Enchants.tableLevelsPaid(result) != null) ? "/still marked" : "");
    }

    private static ItemStack fromTable(ItemStack stack) {
        Enchants.setTableLevelsPaid(stack, 3);
        return stack;
    }

    private static void grindstone() {
        int perLevel = FakePlayer.get(level).getXpNeededForNextLevel();
        say("  XP per level: " + perLevel);
        ItemStack sword = stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.MOB_LOOTING, 5); // total 24, durability 1561
        check("a fifth of 24 as levels, a quarter of durability", "391/" + 24 * perLevel / 5, grind(sword.copy(), ItemStack.EMPTY));
        check("a tenth when enchanted at the table", "391/" + 24 * perLevel / 10, grind(fromTable(sword.copy()), ItemStack.EMPTY));
        ItemStack worn = sword.copy();
        worn.setDamageValue(1500);
        check("never breaks", "1560/" + 24 * perLevel / 5, grind(worn, ItemStack.EMPTY));
        check("books lose nothing", "0/" + 12 * perLevel / 5, grind(stack(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 5), ItemStack.EMPTY));
        check("combining plain tools costs nothing extra", "0/0", grind(stack(Items.IRON_SWORD), stack(Items.IRON_SWORD)));
        check("curses stay and give nothing", "0/0", grind(stack(Items.IRON_SWORD, Enchantments.VANISHING_CURSE, 1), ItemStack.EMPTY));

        AnvilMenu menu = new AnvilMenu(0, FakePlayer.get(level).getInventory(), ContainerLevelAccess.create(level, new BlockPos(8, 230, 8)));
        menu.getSlot(0).set(stack(Items.IRON_SWORD));
        menu.getSlot(1).set(fromTable(stack(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 3)));
        menu.createResult();
        check("the levels paid follow table books in the anvil", 3, Enchants.tableLevelsPaid(menu.getSlot(2).getItem()));

        for (int boost : new int[]{0, 1, 2}) {
            enchantAndGrind(boost, perLevel);
        }
    }

    /** Real table clicks followed by the grindstone, with the Enchanted effect adding levels. */
    private static void enchantAndGrind(int boost, int perLevel) {
        FakePlayer player = FakePlayer.get(level);
        placeTable(level, TABLE, 15, 3, i -> stack(Items.ENCHANTED_BOOK, Enchantments.MOB_LOOTING, 2));
        if (boost > 0) player.forceAddEffect(new net.minecraft.world.effect.MobEffectInstance(CommonClass.ENCHANTED_STATUS_EFFECT, 1000, boost - 1), null);
        int most = 0, boosted = 0, unpaid = 0;
        for (int i = 0; i < 300; i++) {
            Item item = List.of(Items.DIAMOND_SWORD, Items.BOOK, IndexedItems.GOLD_BOUND_BOOK).get(i % 3);
            EnchantmentMenu menu = new EnchantmentMenu(1, player.getInventory(), ContainerLevelAccess.create(level, TABLE));
            menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 64));
            menu.getSlot(0).set(new ItemStack(item));
            int price = Enchants.ceilDiv(menu.costs[2], 10);
            player.experienceLevel = 100;
            menu.clickMenuButton(player, 2);
            ItemStack result = menu.getSlot(0).getItem().copy();
            menu.getSlot(0).set(ItemStack.EMPTY);
            menu.getSlot(1).set(ItemStack.EMPTY);
            if (Enchants.ceilDiv(EnchantCosts.total(result), 10) > price) boosted++;
            if (!Integer.valueOf(price).equals(Enchants.tableLevelsPaid(result)) || 100 - player.experienceLevel != price) unpaid++;
            int xp = Integer.parseInt(grind(result, ItemStack.EMPTY).split("/")[1]);
            most = Math.max(most, xp - price * perLevel);
        }
        player.removeAllEffects();
        clearTable(level, TABLE);
        say("  effect level " + boost + ": " + boosted + " of 300 items worth more than was paid");
        check("effect level " + boost + ": the item remembers the levels paid", 0, unpaid);
        check("effect level " + boost + ": enchanting and grinding never earns XP", true, most <= 0);
        if (boost > 0) check("effect level " + boost + ": the boost was tested", true, boosted > 0);
    }

    // ---------------------------------------------------------------- Combat

    private static int armorPoints(ItemStack stack) {
        var slot = ((net.minecraft.world.item.ArmorItem) stack.getItem()).getEquipmentSlot();
        return (int) stack.getAttributeModifiers(slot).get(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).stream()
                .mapToDouble(net.minecraft.world.entity.ai.attributes.AttributeModifier::getAmount).sum();
    }

    private static float headDropChance() {
        return EntityType.ZOMBIE.create(level).saveWithoutId(new net.minecraft.nbt.CompoundTag()).getList("ArmorDropChances", net.minecraft.nbt.Tag.TAG_FLOAT).getFloat(EquipmentSlot.HEAD.getIndex());
    }

    /** A zombie in a diamond chestplate with this enchantment. */
    private static net.minecraft.world.entity.monster.Zombie armored(Enchantment enchantment, int enchantmentLevel) {
        var zombie = EntityType.ZOMBIE.create(level);
        zombie.setItemSlot(EquipmentSlot.CHEST, stack(Items.DIAMOND_CHESTPLATE, enchantment, enchantmentLevel));
        return zombie;
    }

    /** What the enchantments do in the game: they are code in 1.20.1, each with hooks of its own. */
    private static void enchantments() {
        boolean nerfs = CommonClass.getConfig().isEnableEnchantmentNerfs();
        StringBuilder other = new StringBuilder();
        for (Enchantment e : BuiltInRegistries.ENCHANTMENT) {
            if (e.getMaxLevel() != 5) other.append(BuiltInRegistries.ENCHANTMENT.getKey(e).getPath()).append(' ').append(e.getMaxLevel()).append(' ');
        }
        say("  not level V: " + other);
        check("Silk Touch and curses keep level I", "1/1/1", Enchantments.SILK_TOUCH.getMaxLevel() + "/" + Enchantments.BINDING_CURSE.getMaxLevel() + "/" + Enchantments.VANISHING_CURSE.getMaxLevel());
        boolean fit = true;
        for (Enchantment a : BuiltInRegistries.ENCHANTMENT) {
            for (Enchantment b : BuiltInRegistries.ENCHANTMENT) {
                if (!com.astrazoey.indexed.EnchantmentChanges.isVanilla(a) || !com.astrazoey.indexed.EnchantmentChanges.isVanilla(b)) continue;
                boolean mining = (a == Enchantments.SILK_TOUCH || a == Enchantments.BLOCK_FORTUNE) && (b == Enchantments.SILK_TOUCH || b == Enchantments.BLOCK_FORTUNE);
                fit &= a.isCompatibleWith(b) == (a != b && !mining);
            }
        }
        check("vanilla enchantments fit together, except Fortune and Silk Touch", true, fit);
        check("Fire Aspect fits on axes, not on pickaxes", "true/false", Enchantments.FIRE_ASPECT.canEnchant(new ItemStack(Items.IRON_AXE)) + "/" + Enchantments.FIRE_ASPECT.canEnchant(new ItemStack(Items.IRON_PICKAXE)));
        check("Sharpness V damage", nerfs ? 2.6F : 3F, Enchantments.SHARPNESS.getDamageBonus(5, net.minecraft.world.entity.MobType.UNDEFINED));
        check("Smite V damage", 12.5F, Enchantments.SMITE.getDamageBonus(5, net.minecraft.world.entity.MobType.UNDEAD));
        check("Quick Charge V ticks", nerfs ? 5 : 1, net.minecraft.world.item.CrossbowItem.getChargeDuration(stack(Items.CROSSBOW, Enchantments.QUICK_CHARGE, 5)));
        var sneaking = armored(Enchantments.ALL_DAMAGE_PROTECTION, 5);
        sneaking.setItemSlot(EquipmentSlot.LEGS, stack(Items.IRON_LEGGINGS, Enchantments.SWIFT_SNEAK, 5));
        check("Swift Sneak V", true, Math.abs(EnchantmentHelper.getSneakingSpeedBonus(sneaking) - (nerfs ? 0.5F : 0.75F)) < 0.001);
        try {
            var absorb = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("getDamageAfterMagicAbsorb", net.minecraft.world.damagesource.DamageSource.class, float.class);
            absorb.setAccessible(true);
            float left = (float) absorb.invoke(armored(Enchantments.ALL_DAMAGE_PROTECTION, 4), level.damageSources().generic(), 100F);
            check("Protection IV: damage left of 100", nerfs ? 92 : 84, Math.round(left));
            left = (float) absorb.invoke(armored(Enchantments.BLAST_PROTECTION, 4), level.damageSources().explosion(null, null), 100F);
            check("Blast Protection IV: explosion damage left of 100", 68, Math.round(left));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        FakePlayer player = FakePlayer.get(level);
        BlockPos pos = new BlockPos(8, 250, 8);
        player.setPos(Vec3.atCenterOf(pos));
        AABB area = new AABB(pos).inflate(8);
        // Bows: Infinity's chance, and the arrow's Flame level
        for (int infinity : new int[]{0, 1, 3, 5}) {
            int kept = 0, n = 400;
            for (int i = 0; i < n; i++) {
                ItemStack bow = infinity == 0 ? new ItemStack(Items.BOW) : stack(Items.BOW, Enchantments.INFINITY_ARROWS, infinity);
                ItemStack arrows = new ItemStack(i % 2 == 0 ? Items.ARROW : Items.SPECTRAL_ARROW, 2);
                player.setItemSlot(EquipmentSlot.MAINHAND, bow);
                player.setItemSlot(EquipmentSlot.OFFHAND, arrows);
                bow.releaseUsing(level, player, bow.getUseDuration() - 30);
                if (arrows.getCount() == 2) kept++;
                level.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, area).forEach(Entity::discard);
            }
            check("Infinity " + infinity + " keeps arrows", true, near(infinity == 0 ? 0 : 0.5 + infinity * 0.1, kept / (double) n, 0.08));
        }
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        ItemStack bowWithout = stack(Items.BOW, Enchantments.INFINITY_ARROWS, 5);
        player.setItemSlot(EquipmentSlot.MAINHAND, bowWithout);
        bowWithout.releaseUsing(level, player, bowWithout.getUseDuration() - 30);
        check("Infinity needs an arrow", 0, level.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, area).size());
        for (int flame : new int[]{1, 3, 5}) {
            ItemStack bow = stack(Items.BOW, Enchantments.FLAMING_ARROWS, flame, Enchantments.PUNCH_ARROWS, 2);
            player.setItemSlot(EquipmentSlot.MAINHAND, bow);
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW, 2));
            bow.releaseUsing(level, player, bow.getUseDuration() - 30);
            var arrow = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, area).get(0);
            var target = EntityType.COW.create(level);
            target.setPos(player.position());
            arrow.setDeltaMovement(1, 0, 0);
            try {
                var hit = net.minecraft.world.entity.projectile.AbstractArrow.class.getDeclaredMethod("onHitEntity", net.minecraft.world.phys.EntityHitResult.class);
                hit.setAccessible(true);
                hit.invoke(arrow, new net.minecraft.world.phys.EntityHitResult(target));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            check("Flame " + flame + " burn ticks", (5 + (flame - 1) * 2) * 20, target.getRemainingFireTicks());
            // Being hit pushes by up to 0.4 as well, Punch II by 1.2 (0.9 nerfed)
            say(String.format("    pushed %.2f", target.getDeltaMovement().x));
            arrow.discard();
        }
        for (int multishot : new int[]{0, 1, 3, 5}) {
            ItemStack crossbow = multishot == 0 ? new ItemStack(Items.CROSSBOW) : stack(Items.CROSSBOW, Enchantments.MULTISHOT, multishot);
            ItemStack arrows = new ItemStack(Items.ARROW, 5);
            player.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
            player.setItemSlot(EquipmentSlot.OFFHAND, arrows);
            crossbow.releaseUsing(level, player, 0);
            crossbow.use(level, player, InteractionHand.MAIN_HAND);
            var shot = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, area);
            // Every arrow is off by up to about 2 degrees, neighbours are 10 apart
            double[] angles = shot.stream().mapToDouble(a -> Math.toDegrees(Math.atan2(a.getDeltaMovement().x, a.getDeltaMovement().z))).sorted().toArray();
            boolean apart = true;
            for (int i = 1; i < angles.length; i++) apart &= angles[i] - angles[i - 1] > 5 && angles[i] - angles[i - 1] < 15;
            say("    directions: " + java.util.Arrays.stream(angles).mapToLong(Math::round).boxed().toList());
            check("Multishot " + multishot + ": arrows/apart/arrows used", (1 + 2 * multishot) + "/true/1", shot.size() + "/" + apart + "/" + (5 - arrows.getCount()));
            shot.forEach(Entity::discard);
        }
        // Mending: 10 XP orbs repair 10 + 2 per level
        for (int mending : new int[]{1, 5}) {
            ItemStack pick = stack(Items.DIAMOND_PICKAXE, Enchantments.MENDING, mending);
            pick.setDamageValue(500);
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.MAINHAND, pick);
            player.takeXpDelay = 0;
            new ExperienceOrb(level, 0, 0, 0, 10).playerTouch(player);
            check("Mending " + mending + " repairs", 10 + 2 * mending, 500 - pick.getDamageValue());
        }
        // Attacks: pushed by 0.4 + 0.5 per Knockback level, 0.7 of that with the nerfs
        for (int knockback : new int[]{0, 5}) {
            player.setItemSlot(EquipmentSlot.MAINHAND, knockback == 0 ? ItemStack.EMPTY : stack(Items.STICK, Enchantments.KNOCKBACK, knockback));
            var cow = EntityType.COW.create(level);
            cow.setPos(player.position().add(0, 0, 1));
            level.addFreshEntity(cow);
            player.attack(cow);
            say(String.format("    Knockback %d pushed %.2f", knockback, cow.getDeltaMovement().horizontalDistance()));
            if (knockback == 5) check("Knockback V push", true, Math.abs(cow.getDeltaMovement().horizontalDistance() - (nerfs ? 1.75 : 2.5)) < 0.25);
            cow.discard();
        }
        // Tridents
        var thrown = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.ThrownTrident.class, area);
        thrown.forEach(Entity::discard);
        ItemStack trident = stack(Items.TRIDENT, Enchantments.RIPTIDE, 3);
        player.setItemSlot(EquipmentSlot.MAINHAND, trident);
        boolean wet = player.isInWaterOrRain();
        trident.releaseUsing(level, player, trident.getUseDuration() - 20);
        check("a dry Riptide trident is thrown (wet: " + wet + ")", wet ? 0 : 1, level.getEntitiesOfClass(net.minecraft.world.entity.projectile.ThrownTrident.class, area).size());
        level.getEntitiesOfClass(net.minecraft.world.entity.projectile.ThrownTrident.class, area).forEach(Entity::discard);
        for (EquipmentSlot slot : EquipmentSlot.values()) player.setItemSlot(slot, ItemStack.EMPTY);
        level.getEntitiesOfClass(ItemEntity.class, area).forEach(Entity::discard);
    }

    private static void combat() {
        check("Blast Protection: explosion knockback", 1.0, ProtectionEnchantment.getExplosionKnockbackAfterDampener(armored(Enchantments.BLAST_PROTECTION, 5), 1));
        StringBuilder armor = new StringBuilder();
        for (Item item : new Item[]{Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS, Items.IRON_HELMET}) {
            ItemStack stack = new ItemStack(item);
            armor.append(armorPoints(stack)).append(' ');
        }
        check("chainmail armor points (iron helmet unchanged)", "3 6 5 2 2", armor.toString().trim());
    }

    private static void mobGear() {
        check("equipment drop chance", 0.15F, headDropChance());
        var hard = new DifficultyInstance(Difficulty.HARD, 10_000_000L, 10_000_000L, 1);
        for (var type : List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.PIGLIN)) {
            int count = 6000, armored = 0, pieces = 0, trimmed = 0, mixed = 0, several = 0, bows = 0, armed = 0;
            java.util.Set<Item> weapons = new java.util.HashSet<>();
            for (int i = 0; i < count; i++) {
                Mob mob = (Mob) type.create(level);
                mob.moveTo(8.5, 250, 8.5, 0, 0);
                mob.finalizeSpawn(level, hard, MobSpawnType.COMMAND, null, null);
                java.util.Set<Object> materials = new java.util.HashSet<>();
                int worn = 0;
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack piece = mob.getItemBySlot(slot);
                    if (piece.isEmpty() || !piece.isDamageableItem()) continue;
                    worn++;
                    if (piece.hasTag() && piece.getTag().contains(ArmorTrim.TAG_TRIM_ID)) trimmed++;
                    materials.add(((net.minecraft.world.item.ArmorItem) piece.getItem()).getMaterial());
                }
                pieces += worn;
                if (worn > 0) armored++;
                if (worn > 1) several++;
                if (materials.size() > 1) mixed++;
                ItemStack weapon = mob.getMainHandItem();
                if (weapon.is(Items.BOW)) bows++;
                if (!weapon.isEmpty()) { armed++; weapons.add(weapon.getItem()); }
                mob.getPassengers().forEach(Entity::discard);
                if (mob.getVehicle() != null) mob.getVehicle().discard();
                mob.discard();
            }
            say(String.format("  %s: armored %.3f, trimmed pieces %.2f, mixed sets %d of %d, armed %.3f, bows %.2f, weapons %s", type.toShortString(), armored / (double) count,
                    trimmed / (double) pieces, mixed, several, armed / (double) count, bows / (double) count, weapons));
            check(type.toShortString() + " trims 1 in 4", true, near(0.25, trimmed / (double) pieces, 0.05));
            if (type == EntityType.PIGLIN) {
                check("piglin armor stays golden", 0, mixed);
                continue;
            }
            check(type.toShortString() + " armored as often as in vanilla (15%)", true, near(0.15, armored / (double) count, 0.02));
            check(type.toShortString() + " mixes materials", true, mixed > several / 2);
            check(type.toShortString() + " weapon kinds", true, weapons.size() >= (type == EntityType.ZOMBIE ? 8 : 5));
            if (type == EntityType.SKELETON) check("skeletons with a bow 90%", true, near(0.9, bows / (double) count, 0.02));
            else check("zombies armed as often as in vanilla", true, near(level.getDifficulty() == Difficulty.HARD ? 0.05 : 0.01, armed / (double) count, 0.01));
        }
    }
}
