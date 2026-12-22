package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Constants;
import com.astrazoey.indexed.IndexedConfig;
import com.astrazoey.indexed.Overcharge;
import com.astrazoey.indexed.loot.ChestLootTiers;
import com.astrazoey.indexed.loot.LootTierSettings;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.astrazoey.indexed.registry.IndexedItems;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tiered chest loot. Each chest loot table in {@code loot_table_tiers} (config) has a tier 1..5:
 * <ul>
 *   <li><b>Extra gear:</b> {@link LootTableEvents#MODIFY} adds one pool that, at the tier's gear chance, rolls the
 *   nested table {@code indexed:gear/tier_N} (item lists are data, so datapacks can change them). That table gets an
 *   {@code enchant_with_levels} function with the tier's level range and enchant chance from the config.</li>
 *   <li><b>Existing gear:</b> {@link LootTableEvents#MODIFY_DROPS} enchants unenchanted weapons, tools and armour that the
 *   chest's own pools generated, at the tier's chance, through {@link EnchantmentHelper#enchantItem}.</li>
 * </ul>
 * Both paths go through {@code EnchantmentHelper.selectEnchantment}, so Indexed's level-V scaling, clamps and the
 * "Overcharged gear never has Mending" swap apply. Entity, block, fishing, archaeology and gameplay tables are never
 * tiered: only table ids in the tier map are touched, and only in a container (origin, no block/damage) context.
 * <p>
 * MODIFY_DROPS also fires for nested tables. Stacks are tracked by identity (ItemStack has no equals/hashCode) so that
 * each stack is considered once, and a chest that nests another tiered table (e.g. D&T dungeons nesting
 * {@code minecraft:chests/simple_dungeon}) only keeps its own roll of Indexed gear, at its own tier's chance.
 */
public final class IndexedChestLoot {

    /** Vanilla {@code #minecraft:on_random_loot} plus D&T's enchantments (optional entries; plain vanilla without D&T). */
    public static final TagKey<Enchantment> CHEST_GEAR_WITH_DNT = TagKey.create(Registries.ENCHANTMENT, CommonClass.id("chest_gear_with_dnt"));

    private static final String GEAR_TABLE_PREFIX = "gear/tier_";

    /** Gear from one roll of an {@code indexed:gear/tier_N} table; claimed by the first (innermost) tiered table that sees it. */
    private static final class GearBatch {
        boolean claimed;
    }

    /** Marker: this stack was already considered by a tiered table's enchant pass. */
    private static final Object DECIDED = new Object();

    private static final ThreadLocal<Map<ItemStack, Object>> TRACKED = ThreadLocal.withInitial(WeakHashMap::new);

    /** Debug counters: how often the enchant pass ran per table id (shown by /indexeddebug loot). */
    static final Map<String, Integer> PASS_COUNTS = new ConcurrentHashMap<>();

    private IndexedChestLoot() {
    }

    public static ResourceKey<LootTable> gearTable(int tier) {
        return ResourceKey.create(Registries.LOOT_TABLE, CommonClass.id(GEAR_TABLE_PREFIX + tier));
    }

    /** 1..5 for {@code indexed:gear/tier_N}, else 0. */
    static int gearTableTier(Identifier id) {
        if (!Constants.MOD_ID.equals(id.getNamespace()) || !id.getPath().startsWith(GEAR_TABLE_PREFIX)) {
            return 0;
        }
        try {
            int tier = Integer.parseInt(id.getPath().substring(GEAR_TABLE_PREFIX.length()));
            return tier >= ChestLootTiers.MIN_TIER && tier <= ChestLootTiers.MAX_TIER ? tier : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            IndexedConfig config = CommonClass.getConfig();
            if (config == null || !config.isLootGearEnabled()) {
                return;
            }
            int gearTier = gearTableTier(key.identifier());
            if (gearTier > 0) {
                LootTierSettings settings = config.getLootTierSettings(gearTier);
                float chance = Math.min(1f, settings.gear_enchant_chance * config.getLootEnchantChanceMultiplier());
                if (chance <= 0f) {
                    return;
                }
                EnchantWithLevelsFunction.Builder enchant = new EnchantWithLevelsFunction.Builder(
                        ContextIntProviders.between(settings.minLevel(), settings.maxLevel()))
                        .withOptions(enchantOptions(registries.lookupOrThrow(Registries.ENCHANTMENT), gearTier, config));
                if (chance < 1f) {
                    enchant.when(Holder.direct(LootItemRandomChanceCondition.randomChance(chance).build()));
                }
                tableBuilder.apply(enchant.build());
                return;
            }

            int tier = config.getLootTier(key.identifier().toString());
            if (tier == 0) {
                return;
            }
            float chance = Math.min(1f, config.getLootTierSettings(tier).gear_chance * config.getLootGearChanceMultiplier());
            if (chance <= 0f) {
                return;
            }
            var gear = registries.lookupOrThrow(Registries.LOOT_TABLE).get(gearTable(tier));
            if (gear.isEmpty()) {
                Constants.LOG.warn("Indexed gear table {} is missing; {} gets no extra gear", gearTable(tier).identifier(), key.identifier());
                return;
            }
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ContextIntProviders.exactly(1))
                    .add(NestedLootTable.lootTableReference(gear.get()));
            if (chance < 1f) {
                pool.when(Holder.direct(LootItemRandomChanceCondition.randomChance(chance).build()));
            }
            tableBuilder.pool(pool.build());
        });

        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
            IndexedConfig config = CommonClass.getConfig();
            if (config == null || !config.isLootGearEnabled() || drops.isEmpty()) {
                return;
            }
            Optional<ResourceKey<LootTable>> key = table.unwrapKey();
            if (key.isEmpty()) {
                return;
            }
            Identifier id = key.get().identifier();
            Map<ItemStack, Object> tracked = TRACKED.get();

            if (gearTableTier(id) > 0) {
                // Already handled by the gear table's own enchant function: the chest pass must not re-roll these
                GearBatch batch = new GearBatch();
                for (ItemStack stack : drops) {
                    tracked.put(stack, batch);
                }
                return;
            }

            int tier = config.getLootTier(id.toString());
            if (tier == 0 || !isContainerContext(context)) {
                return;
            }
            keepOnlyOwnGearRoll(drops, tracked);
            enchantExistingGear(tier, config, context, drops, tracked);
            PASS_COUNTS.merge(id.toString(), 1, Integer::sum);
        });
    }

    /** For /indexeddebug lootsim: whether a generated stack came from an {@code indexed:gear/tier_N} roll. */
    static boolean isIndexedGear(ItemStack stack) {
        return TRACKED.get().get(stack) instanceof GearBatch;
    }

    /** For /indexeddebug lootsim: how many separate Indexed gear rolls ended up in one generated chest. */
    static long gearRollCount(List<ItemStack> drops) {
        Map<ItemStack, Object> tracked = TRACKED.get();
        return drops.stream().map(tracked::get).filter(o -> o instanceof GearBatch).distinct().count();
    }

    /** Chests, barrels, vaults, /loot ... loot: an origin, but no block being broken and no entity being killed. */
    static boolean isContainerContext(LootContext context) {
        return context.hasParameter(LootContextParams.ORIGIN)
                && !context.hasParameter(LootContextParams.BLOCK_STATE)
                && !context.hasParameter(LootContextParams.DAMAGE_SOURCE);
    }

    /**
     * Nested tables finish (and fire MODIFY_DROPS) before their parent, so a gear roll from a nested tiered table is
     * already claimed when the parent sees it: the parent drops it and keeps only its own, unclaimed roll.
     */
    private static void keepOnlyOwnGearRoll(List<ItemStack> drops, Map<ItemStack, Object> tracked) {
        drops.removeIf(stack -> tracked.get(stack) instanceof GearBatch batch && batch.claimed);
        for (ItemStack stack : drops) {
            if (tracked.get(stack) instanceof GearBatch batch) {
                batch.claimed = true;
            }
        }
    }

    private static void enchantExistingGear(int tier, IndexedConfig config, LootContext context, List<ItemStack> drops, Map<ItemStack, Object> tracked) {
        LootTierSettings settings = config.getLootTierSettings(tier);
        float chance = Math.min(1f, settings.existing_gear_enchant_chance * config.getLootEnchantChanceMultiplier());
        RandomSource random = context.getRandom();
        RegistryAccess registryAccess = context.getLevel().registryAccess();
        Optional<HolderSet<Enchantment>> options = null;

        for (ItemStack stack : drops) {
            if (tracked.containsKey(stack)) {
                continue; // Indexed gear, or already considered by a nested tiered table
            }
            tracked.put(stack, DECIDED);
            if (chance <= 0f || !isEnchantableGear(stack) || stack.isEnchanted() || random.nextFloat() >= chance) {
                continue;
            }
            if (options == null) {
                options = Optional.of(enchantOptions(registryAccess.lookupOrThrow(Registries.ENCHANTMENT), tier, config));
            }
            int level = random.nextIntBetweenInclusive(settings.minLevel(), settings.maxLevel());
            // Gear (never a book here) is enchanted in place; selectEnchantment already swaps Mending on Overcharged results
            EnchantmentHelper.enchantItem(random, stack, level, registryAccess, options);
            if (Overcharge.isOvercharged(stack) && Overcharge.hasMending(stack)) {
                List<Holder<Enchantment>> pool = registryAccess.lookupOrThrow(Registries.ENCHANTMENT).listElements()
                        .<Holder<Enchantment>>map(h -> h)
                        .filter(h -> !IndexedEnchantmentTags.isLootOnly(h))
                        .toList();
                Overcharge.removeMendingIfOvercharged(stack, pool, random);
            }
        }
    }

    /** Damageable weapons, tools, armour and shields. Books, elytra, horse/wolf armour, fishing rods etc. are not. */
    static boolean isEnchantableGear(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem()
                || stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK) || stack.is(IndexedItems.GOLD_BOUND_BOOK)) {
            return false;
        }
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.PICKAXES)
                || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES) || stack.is(ItemTags.SPEARS)
                || stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR)
                || stack.is(ItemTags.LEG_ARMOR) || stack.is(ItemTags.FOOT_ARMOR)
                || stack.is(Items.BOW) || stack.is(Items.CROSSBOW) || stack.is(Items.TRIDENT)
                || stack.is(Items.MACE) || stack.is(Items.SHIELD);
    }

    /** {@code #minecraft:on_random_loot} like vanilla chests; from {@code loot_dnt_enchantments_min_tier} up, plus D&T's. */
    static HolderSet<Enchantment> enchantOptions(HolderGetter<Enchantment> enchantments, int tier, IndexedConfig config) {
        int dntMinTier = config.getLootDntEnchantmentsMinTier();
        boolean withDnt = dntMinTier > 0 && tier >= dntMinTier;
        if (withDnt) {
            Optional<HolderSet.Named<Enchantment>> withDntTag = enchantments.get(CHEST_GEAR_WITH_DNT);
            if (withDntTag.isPresent()) {
                return withDntTag.get();
            }
        }
        return enchantments.getOrThrow(EnchantmentTags.ON_RANDOM_LOOT);
    }
}
