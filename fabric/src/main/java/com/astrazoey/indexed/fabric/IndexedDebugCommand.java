package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.IndexedConfig;
import com.astrazoey.indexed.MaxEnchantingSlots;
import com.astrazoey.indexed.Overcharge;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Dev-environment-only sanity checks (registered only when Fabric runs in a development environment):
 * <pre>
 * /indexeddebug fortune [breaks]  - simulated block breaks per Fortune level, average drop multipliers
 * /indexeddebug mending           - XP orbs vs Overcharged Mending items (fake player)
 * /indexeddebug xp                - XP per level with enable_linear_xp on and off (fake player)
 * /indexeddebug overcharge [n]    - enchanting table / loot generation: Overcharged gear with Mending
 * /indexeddebug lootsim [chests]  - tiered chest loot: gear chance, enchanted share, levels, Overcharged/Mending; non-chest tables untouched
 * /indexeddebug mechanics        - PASS/FAIL checks: anvil costs and repairs
 * /indexeddebug dnt [rolls]       - Dungeons and Taverns compat: definitions, table/Gilded Book rolls, D&T loot, /enchant, anvil
 * </pre>
 */
public final class IndexedDebugCommand {

    // Vanilla chests with enchanted gear (tables with exploration maps are skipped: they search for structures and stall the tick)
    private static final java.util.Set<String> GEAR_CHESTS = java.util.Set.of(
            "chests/end_city_treasure", "chests/bastion_treasure", "chests/bastion_other", "chests/bastion_bridge",
            "chests/bastion_hoglin_stable", "chests/ancient_city", "chests/stronghold_corridor", "chests/stronghold_crossing",
            "chests/simple_dungeon", "chests/ruined_portal", "chests/desert_pyramid", "chests/jungle_temple",
            "chests/woodland_mansion", "chests/nether_bridge", "chests/abandoned_mineshaft", "chests/abandoned_camp_common_chest",
            "chests/shipwreck_treasure", "chests/pillager_outpost", "chests/trial_chambers/reward_rare", "chests/trial_chambers/reward_ominous_rare");

    private IndexedDebugCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("indexeddebug").requires(source -> source.hasPermission(2))
                .then(Commands.literal("fortune")
                        .executes(ctx -> fortune(ctx, 10000))
                        .then(Commands.argument("breaks", IntegerArgumentType.integer(1, 1000000)).executes(ctx -> fortune(ctx, IntegerArgumentType.getInteger(ctx, "breaks")))))
                .then(Commands.literal("mending").executes(IndexedDebugCommand::mending))
                .then(Commands.literal("xp").executes(IndexedDebugCommand::xp))
                .then(Commands.literal("overcharge")
                        .executes(ctx -> overcharge(ctx, 20000))
                        .then(Commands.argument("rolls", IntegerArgumentType.integer(1, 1000000)).executes(ctx -> overcharge(ctx, IntegerArgumentType.getInteger(ctx, "rolls")))))
                .then(Commands.literal("lootsim")
                        .executes(ctx -> IndexedLootDebug.run(ctx, 1000))
                        .then(Commands.argument("chests", IntegerArgumentType.integer(1, 100000)).executes(ctx -> IndexedLootDebug.run(ctx, IntegerArgumentType.getInteger(ctx, "chests")))))
                .then(Commands.literal("mechanics").executes(IndexedMechanicsDebug::run))
                .then(Commands.literal("switches").executes(IndexedMechanicsDebug::runSwitches))
                .then(Commands.literal("biomes").executes(IndexedMechanicsDebug::runBiomes))
                .then(Commands.literal("dnt")
                        .executes(ctx -> IndexedDntDebug.run(ctx, 2000))
                        .then(Commands.argument("rolls", IntegerArgumentType.integer(1, 1000000)).executes(ctx -> IndexedDntDebug.run(ctx, IntegerArgumentType.getInteger(ctx, "rolls"))))));
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }

    private static Holder<Enchantment> ench(ServerLevel level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    // ---------------------------------------------------------------- Fortune

    private static int fortune(CommandContext<CommandSourceStack> ctx, int breaks) {
        ServerLevel level = ctx.getSource().getLevel();
        IndexedConfig config = CommonClass.getConfig();
        boolean original = config.isEnableEnchantmentNerfs();
        try {
            for (boolean nerfs : new boolean[]{true, false}) {
                config.setEnableEnchantmentNerfs(nerfs);
                say(ctx, "== Fortune, " + breaks + " breaks per level, enable_enchantment_nerfs=" + nerfs + " (avg drops; multiplier vs Fortune 0) ==");
                fortuneRow(ctx, level, breaks, "iron_ore -> raw_iron (ore_drops)", Blocks.IRON_ORE.defaultBlockState(), Items.RAW_IRON);
                fortuneRow(ctx, level, breaks, "diamond_ore -> diamond (ore_drops)", Blocks.DIAMOND_ORE.defaultBlockState(), Items.DIAMOND);
                fortuneRow(ctx, level, breaks, "copper_ore -> raw_copper (ore_drops)", Blocks.COPPER_ORE.defaultBlockState(), Items.RAW_COPPER);
                fortuneRow(ctx, level, breaks, "wheat age 7 -> seeds (binomial)", ((CropBlock) Blocks.WHEAT).getStateForAge(7), Items.WHEAT_SEEDS);
                fortuneRow(ctx, level, breaks, "glowstone -> dust (uniform, limit 4)", Blocks.GLOWSTONE.defaultBlockState(), Items.GLOWSTONE_DUST);
                fortuneRow(ctx, level, breaks, "melon -> slice (uniform, limit 9)", Blocks.MELON.defaultBlockState(), Items.MELON_SLICE);
                fortuneRow(ctx, level, breaks, "gravel -> flint (table_bonus)", Blocks.GRAVEL.defaultBlockState(), Items.FLINT);
                fortuneRow(ctx, level, breaks, "oak_leaves -> sapling (table_bonus)", Blocks.OAK_LEAVES.defaultBlockState(), Items.OAK_SAPLING);
            }
            // Looting must be unaffected (it doesn't use apply_bonus, but check the context flag is clean)
            say(ctx, "Fortune context flag after run (must be false or stale-but-overwritten): " + com.astrazoey.indexed.FortuneBalance.isFortuneBonus());
        } finally {
            config.setEnableEnchantmentNerfs(original);
        }
        return 1;
    }

    private static void fortuneRow(CommandContext<CommandSourceStack> ctx, ServerLevel level, int breaks, String label, BlockState state, Item target) {
        Optional<ResourceKey<LootTable>> key = Optional.of(state.getBlock().getLootTable());
        if (key.isEmpty()) {
            say(ctx, label + ": no loot table");
            return;
        }
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key.get());
        Holder<Enchantment> fortune = ench(level, Enchantments.FORTUNE);
        StringBuilder sb = new StringBuilder(label).append(':');
        double base = 0;
        for (int fortuneLevel = 0; fortuneLevel <= 5; fortuneLevel++) {
            ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
            if (fortuneLevel > 0) {
                tool.enchant(fortune, fortuneLevel);
            }
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .withParameter(LootContextParams.TOOL, tool)
                    .withParameter(LootContextParams.BLOCK_STATE, state)
                    .create(LootContextParamSets.BLOCK);
            long total = 0;
            int max = 0;
            for (int i = 0; i < breaks; i++) {
                int count = 0;
                for (ItemStack drop : table.getRandomItems(params)) {
                    if (drop.is(target)) {
                        count += drop.getCount();
                    }
                }
                total += count;
                max = Math.max(max, count);
            }
            double avg = (double) total / breaks;
            if (fortuneLevel == 0) {
                base = avg;
            }
            sb.append(String.format(" | F%d avg %.3f", fortuneLevel, avg));
            if (fortuneLevel > 0 && base > 0) {
                sb.append(String.format(" (x%.3f)", avg / base));
            }
            sb.append(" max ").append(max);
        }
        say(ctx, sb.toString());
    }

    // ---------------------------------------------------------------- Mending

    private static int mending(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        Holder<Enchantment> mending = ench(level, Enchantments.MENDING);
        int cap = MaxEnchantingSlots.getEnchantType(new ItemStack(Items.DIAMOND_PICKAXE)).getMaxEnchantingSlots();

        ItemStack overcharged = new ItemStack(Items.DIAMOND_PICKAXE);
        overcharged.enchant(mending, 1);
        overcharged.enchant(ench(level, Enchantments.EFFICIENCY), Math.min(5, cap));
        overcharged.enchant(ench(level, Enchantments.UNBREAKING), 5);
        overcharged.enchant(ench(level, Enchantments.FORTUNE), 5);
        overcharged.setDamageValue(500);
        ItemStack normalPick = new ItemStack(Items.DIAMOND_PICKAXE);
        normalPick.enchant(mending, 1);
        normalPick.setDamageValue(500);
        ItemStack normalBoots = new ItemStack(Items.DIAMOND_BOOTS);
        normalBoots.enchant(mending, 1);
        normalBoots.setDamageValue(100);
        say(ctx, "diamond_pickaxe cap " + cap + "; test pickaxe slots " + MaxEnchantingSlots.getCurrent(overcharged)
                + ", overcharged=" + Overcharge.isOvercharged(overcharged) + "; control pickaxe overcharged=" + Overcharge.isOvercharged(normalPick));

        orbCase(ctx, level, "A: only an Overcharged Mending pickaxe", overcharged.copy(), ItemStack.EMPTY);
        orbCase(ctx, level, "B: Overcharged pickaxe + normal Mending boots", overcharged.copy(), normalBoots.copy());
        orbCase(ctx, level, "C (control): normal Mending pickaxe", normalPick.copy(), ItemStack.EMPTY);
        return 1;
    }

    private static void orbCase(CommandContext<CommandSourceStack> ctx, ServerLevel level, String label, ItemStack hand, ItemStack feet) {
        FakePlayer player = FakePlayer.get(level);
        player.setItemSlot(EquipmentSlot.MAINHAND, hand);
        player.setItemSlot(EquipmentSlot.FEET, feet);
        player.experienceLevel = 0;
        player.experienceProgress = 0;
        player.totalExperience = 0;
        int handBefore = hand.getDamageValue();
        int feetBefore = feet.isEmpty() ? 0 : feet.getDamageValue();
        int orbs = 5;
        for (int i = 0; i < orbs; i++) {
            player.takeXpDelay = 0;
            ExperienceOrb orb = new ExperienceOrb(level, 0, 0, 0, 10);
            orb.playerTouch(player);
        }
        String feetText = feet.isEmpty() ? "" : ", boots damage " + feetBefore + " -> " + player.getItemBySlot(EquipmentSlot.FEET).getDamageValue();
        say(ctx, label + ": " + orbs + " orbs x 10 XP -> pickaxe damage " + handBefore + " -> " + player.getItemBySlot(EquipmentSlot.MAINHAND).getDamageValue()
                + feetText + ", player totalExperience +" + player.totalExperience);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
    }

    // ---------------------------------------------------------------- Linear XP

    private static int xp(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        IndexedConfig config = CommonClass.getConfig();
        boolean original = config.isEnableLinearXp();
        say(ctx, "config/indexed.json currently: enable_linear_xp=" + original + ", linear_xp_amount=" + config.getLinearXpAmount()
                + " -> L20 needs " + xpNeededAt(FakePlayer.get(level), 20));
        try {
            for (boolean linear : new boolean[]{true, false}) {
                config.setEnableLinearXp(linear);
                FakePlayer player = FakePlayer.get(level);
                StringBuilder sb = new StringBuilder("enable_linear_xp=" + linear + " (amount " + config.getLinearXpAmount() + "): XP needed for next level at");
                for (int lvl : new int[]{0, 5, 15, 20, 30, 40}) {
                    player.experienceLevel = lvl;
                    sb.append(" L").append(lvl).append('=').append(player.getXpNeededForNextLevel());
                }
                player.experienceLevel = 0;
                player.experienceProgress = 0;
                player.totalExperience = 0;
                player.giveExperiencePoints(1395);
                sb.append("; 1395 XP from 0 -> level ").append(player.experienceLevel);
                say(ctx, sb.toString());
                player.experienceLevel = 0;
                player.experienceProgress = 0;
                player.totalExperience = 0;
            }
        } finally {
            config.setEnableLinearXp(original);
        }
        return 1;
    }

    private static int xpNeededAt(FakePlayer player, int lvl) {
        int saved = player.experienceLevel;
        player.experienceLevel = lvl;
        int needed = player.getXpNeededForNextLevel();
        player.experienceLevel = saved;
        return needed;
    }

    // ---------------------------------------------------------------- Overcharged gear generation

    private static int overcharge(CommandContext<CommandSourceStack> ctx, int rolls) {
        ServerLevel level = ctx.getSource().getLevel();
        RandomSource random = RandomSource.create(12345L);
        HolderLookup.RegistryLookup<Enchantment> registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<Holder<Enchantment>> tablePool = registry.get(EnchantmentTags.IN_ENCHANTING_TABLE).map(s -> s.stream().toList()).orElseThrow();

        List<Holder<Enchantment>> fullPool = registry.listElements().map(h -> (Holder<Enchantment>) h).toList();
        // 1) Enchanting table selection (selectEnchantment), level 30, on gear with different caps.
        //    "table" = the real #in_enchanting_table pool; "all" = every enchantment incl. Mending (exercises the swap)
        for (List<Holder<Enchantment>> pool : List.of(tablePool, fullPool))
        for (Item item : new Item[]{Items.DIAMOND_PICKAXE, Items.GOLDEN_SWORD, Items.LEATHER_BOOTS, Items.BOW, Items.FISHING_ROD, Items.IRON_CHESTPLATE}) {
            int over = 0, overWithMending = 0, mendingTotal = 0;
            for (int i = 0; i < rolls; i++) {
                ItemStack stack = new ItemStack(item);
                List<EnchantmentInstance> picked = EnchantmentHelper.selectEnchantment(random, stack, 30, pool.stream());
                EnchantmentHelper.updateEnchantments(stack, m -> picked.forEach(e -> m.set(e.enchantment, e.level)));
                boolean mendingPresent = Overcharge.hasMending(stack);
                if (mendingPresent) mendingTotal++;
                if (Overcharge.isOvercharged(stack)) {
                    over++;
                    if (mendingPresent) overWithMending++;
                }
            }
            say(ctx, String.format((pool == tablePool ? "table" : "all-enchantments") + " L30 %s (cap %d): %d rolls, Overcharged %d, Overcharged with Mending %d, any Mending %d",
                    BuiltInRegistries.ITEM.getKey(item), MaxEnchantingSlots.getEnchantType(new ItemStack(item)).getMaxEnchantingSlots(), rolls, over, overWithMending, mendingTotal));
        }

        // 2) Every indexed loot table, chest context
        LootParams chestParams = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        var lootRegistry = level.getServer().reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE);
        lootRegistry.registryKeySet().stream().filter(k -> k.location().getNamespace().equals("indexed") || GEAR_CHESTS.contains(k.location().getPath())).sorted((a, b) -> a.location().compareTo(b.location())).forEach(key -> {
            LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
            int gear = 0, over = 0, overWithMending = 0, booksWithMending = 0;
            int tableRolls = Math.max(1, rolls / 10);
            for (int i = 0; i < tableRolls; i++) {
                for (ItemStack stack : table.getRandomItems(chestParams)) {
                    if (stack.is(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream().anyMatch(Overcharge::isMending)) {
                        booksWithMending++;
                    }
                    if (Overcharge.hasCap(stack)) {
                        gear++;
                        if (Overcharge.isOvercharged(stack)) {
                            over++;
                            if (Overcharge.hasMending(stack)) overWithMending++;
                        }
                    }
                }
            }
            if (gear == 0 && booksWithMending == 0) return;
            say(ctx, String.format("loot %s x%d: capped gear %d, Overcharged %d, Overcharged with Mending %d, Mending books %d",
                    key.location(), tableRolls, gear, over, overWithMending, booksWithMending));
        });

        // 3) Forced case: enchant_randomly(options=[mending]) on gear that is already at/over its cap
        LootItemFunction addMending = EnchantRandomlyFunction.randomEnchantment().withOneOf(HolderSet.direct(registry.getOrThrow(Enchantments.MENDING))).build();
        LootContext lootContext = new LootContext.Builder(chestParams).create(Optional.empty());
        int stillMending = 0, replaced = 0, slotsKept = 0;
        for (int i = 0; i < 1000; i++) {
            ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
            int cap = MaxEnchantingSlots.getEnchantType(stack).getMaxEnchantingSlots();
            stack.enchant(registry.getOrThrow(Enchantments.SHARPNESS), Math.min(5, cap));
            if (cap > 5) stack.enchant(registry.getOrThrow(Enchantments.UNBREAKING), Math.min(5, cap - 5));
            if (cap > 10) stack.enchant(registry.getOrThrow(Enchantments.LOOTING), Math.min(5, cap - 10));
            int before = MaxEnchantingSlots.getCurrent(stack);
            ItemStack result = addMending.apply(stack, lootContext);
            if (Overcharge.hasMending(result)) stillMending++;
            else if (MaxEnchantingSlots.getCurrent(result) > before) replaced++;
            if (MaxEnchantingSlots.getCurrent(result) > before) slotsKept++;
        }
        say(ctx, "forced enchant_randomly[mending] on at-cap diamond swords x1000: still have Mending " + stillMending
                + ", Mending replaced by another enchantment " + replaced + ", slot count increased as intended " + slotsKept);
        return 1;
    }
}
