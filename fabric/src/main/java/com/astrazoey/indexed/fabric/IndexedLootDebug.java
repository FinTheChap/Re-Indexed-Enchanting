package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.IndexedConfig;
import com.astrazoey.indexed.Overcharge;
import com.astrazoey.indexed.compat.DungeonsAndTaverns;
import com.mojang.brigadier.context.CommandContext;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * {@code /indexeddebug lootsim [chests]} (dev only): generates sample tiered chest tables in a chest context and reports
 * gear chance, enchanted share, levels, Overcharged and Overcharged-with-Mending counts. Then runs fishing, block and
 * entity tables and checks the tiered enchant pass never ran for them.
 */
final class IndexedLootDebug {

    private static final List<String> SAMPLES = List.of(
            "minecraft:chests/village/village_weaponsmith",
            "minecraft:chests/simple_dungeon",
            "minecraft:chests/desert_pyramid",
            "minecraft:chests/pillager_outpost",
            "minecraft:chests/woodland_mansion",
            "minecraft:chests/trial_chambers/reward",
            "minecraft:chests/end_city_treasure",
            "minecraft:chests/trial_chambers/reward_ominous",
            // Dungeons and Taverns (skipped when not loaded)
            "nova_structures:chests/surface_dungeon/main_loot",   // T2, nests minecraft:chests/simple_dungeon (T1)
            "nova_structures:chests/jungle_ruins/jungle_ruins_house", // T2, nests minecraft:chests/jungle_temple (T2)
            "nova_structures:chests/illager_camp",
            "minecraft:chests/illager_mansion/vindicator_chest",
            "nova_structures:chests/shrine/combat_shrine/vault_ominous");

    private IndexedLootDebug() {
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }

    static int run(CommandContext<CommandSourceStack> ctx, int chests) {
        ServerLevel level = ctx.getSource().getLevel();
        IndexedConfig config = CommonClass.getConfig();
        var server = level.getServer();
        var lootRegistry = server.reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE);
        LootParams chestParams = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        say(ctx, "lootsim: loot_gear_enabled=" + config.isLootGearEnabled() + ", " + chests + " chests per table");

        for (String id : SAMPLES) {
            ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(id));
            if (lootRegistry.get(key).isEmpty()) {
                say(ctx, id + ": not loaded, skipped");
                continue;
            }
            LootTable table = server.reloadableRegistries().getLootTable(key);
            int withGear = 0, gear = 0, enchanted = 0, indexedGear = 0, indexedEnchanted = 0, existingGear = 0, existingEnchanted = 0;
            int overcharged = 0, overchargedMending = 0, dntGear = 0, multiRoll = 0, mending = 0;
            long enchantmentCount = 0, levelSum = 0, totalSum = 0;
            int maxLevel = 0, maxTotal = 0;
            for (int i = 0; i < chests; i++) {
                // Raw generation: getRandomItems' stack splitter copies count-1 stacks, which hides the identity tracking
                ObjectArrayList<ItemStack> drops = new ObjectArrayList<>();
                table.getRandomItemsRaw(chestParams, drops::add);
                if (IndexedChestLoot.gearRollCount(drops) > 1) multiRoll++;
                boolean any = false;
                for (ItemStack stack : drops) {
                    if (!IndexedChestLoot.isEnchantableGear(stack)) continue;
                    any = true;
                    gear++;
                    boolean fromIndexed = IndexedChestLoot.isIndexedGear(stack);
                    if (fromIndexed) indexedGear++; else existingGear++;
                    if (!stack.isEnchanted()) continue;
                    enchanted++;
                    if (fromIndexed) indexedEnchanted++; else existingEnchanted++;
                    int total = 0;
                    boolean dnt = false;
                    for (var entry : stack.getEnchantments().entrySet()) {
                        Holder<Enchantment> enchantment = entry.getKey();
                        int lvl = entry.getIntValue();
                        enchantmentCount++;
                        levelSum += lvl;
                        total += lvl;
                        maxLevel = Math.max(maxLevel, lvl);
                        dnt |= enchantment.unwrapKey().map(DungeonsAndTaverns::isDntEnchantment).orElse(false);
                    }
                    totalSum += total;
                    maxTotal = Math.max(maxTotal, total);
                    if (dnt) dntGear++;
                    if (Overcharge.hasMending(stack)) mending++;
                    if (Overcharge.isOvercharged(stack)) {
                        overcharged++;
                        if (Overcharge.hasMending(stack)) overchargedMending++;
                    }
                }
                if (any) withGear++;
            }
            int tier = config.getLootTier(id);
            say(ctx, String.format("%s T%d: chests with gear %.1f%%, gear/chest %.2f, enchanted %.1f%% (Indexed gear %d: %.1f%%, chest's own gear %d: %.1f%%), "
                            + "avg lvl/enchantment %.2f, max lvl %d, avg total lvl %.2f, max total %d, Overcharged %.1f%% of enchanted, "
                            + "with Mending %d, Overcharged with Mending %d, with D&T enchantment %d, chests with >1 Indexed gear roll %d",
                    id, tier, 100.0 * withGear / chests, (double) gear / chests, pct(enchanted, gear),
                    indexedGear, pct(indexedEnchanted, indexedGear), existingGear, pct(existingEnchanted, existingGear),
                    enchantmentCount == 0 ? 0 : (double) levelSum / enchantmentCount, maxLevel,
                    enchanted == 0 ? 0 : (double) totalSum / enchanted, maxTotal, pct(overcharged, enchanted),
                    mending, overchargedMending, dntGear, multiRoll));
        }

        // Non-chest tables: the tiered pass must never run, and no Indexed gear may appear
        IndexedChestLoot.PASS_COUNTS.clear();
        int indexedOutside = 0;
        LootParams fishing = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD)).create(LootContextParamSets.FISHING);
        LootParams block = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.BLOCK_STATE, Blocks.IRON_ORE.defaultBlockState())
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.IRON_PICKAXE)).create(LootContextParamSets.BLOCK);
        Zombie zombie = EntityType.ZOMBIE.create(level);
        LootParams entity = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.THIS_ENTITY, zombie)
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
        String[][] others = {{"indexed:gameplay/fishing", "f"}, {"indexed:gameplay/fishing/treasure", "f"},
                {"minecraft:blocks/iron_ore", "b"}, {"minecraft:entities/zombie", "e"}, {"minecraft:entities/wither_skeleton", "e"}};
        for (String[] other : others) {
            LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(other[0])));
            LootParams params = switch (other[1]) { case "f" -> fishing; case "b" -> block; default -> entity; };
            int unenchantedGear = 0, gear = 0;
            for (int i = 0; i < chests; i++) {
                for (ItemStack stack : table.getRandomItems(params)) {
                    if (IndexedChestLoot.isIndexedGear(stack)) indexedOutside++;
                    if (stack.isDamageableItem()) {
                        gear++;
                        if (!stack.isEnchanted()) unenchantedGear++;
                    }
                }
            }
            say(ctx, String.format("non-chest %s x%d: damageable items %d (unenchanted %d)", other[0], chests, gear, unenchantedGear));
        }
        // Same chest table with a block context (as if broken): must be skipped too
        LootParams chestAsBlock = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.BLOCK_STATE, Blocks.CHEST.defaultBlockState())
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY).create(LootContextParamSets.BLOCK);
        server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse("minecraft:chests/village/village_weaponsmith")))
                .getRandomItems(chestAsBlock);
        say(ctx, "tiered pass ran for non-chest contexts/tables: " + IndexedChestLoot.PASS_COUNTS + " (expected {}), Indexed gear outside chests: " + indexedOutside);
        if (zombie != null) zombie.discard();
        return 1;
    }

    private static double pct(int part, int whole) {
        return whole == 0 ? 0 : 100.0 * part / whole;
    }
}
