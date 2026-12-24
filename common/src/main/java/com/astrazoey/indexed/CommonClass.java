package com.astrazoey.indexed;

import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.world.item.enchantment.Enchantment;
import com.astrazoey.indexed.blocks.CrystalGlobeBlock;
import com.astrazoey.indexed.mixin.CriteriaTriggersAccessor;
import com.astrazoey.indexed.registry.IndexedItems;
import com.astrazoey.indexed.registry.IndexedParticles;
import com.astrazoey.indexed.status_effects.EnchantedStatusEffect;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.NotNull;

/**
 * Common initialization logic shared across all loaders.
 * Registers all game objects and holds the loaded config.
 */
public class CommonClass {

    private static IndexedConfig config;
    private static boolean initialized = false;

    /**
     * Runs the loader-agnostic initialization.
     * Each loader calls this from its own entrypoint.
     * Idempotent: registration must only happen once.
     */
    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        loadConfig();

        IndexedItems.registerItems();
        Registry.register(BuiltInRegistries.ENCHANTMENT, id("forgery"), FORGERY);
        com.astrazoey.indexed.loot.FishingBookFunction.init();
        com.astrazoey.indexed.loot.FishingBiomeCheck.init();

        //Blocks
        Registry.register(BuiltInRegistries.BLOCK, ResourceKey.create(Registries.BLOCK, new ResourceLocation(Constants.MOD_ID, "crystal_globe")), CRYSTAL_GLOBE);
        Registry.register(BuiltInRegistries.ITEM, new ResourceLocation(Constants.MOD_ID, "crystal_globe"), new BlockItem(CRYSTAL_GLOBE, new Item.Properties()));

        //Sounds
        Registry.register(BuiltInRegistries.SOUND_EVENT, CRYSTAL_USE_SOUND, CRYSTAL_USE_SOUND_EVENT);
        Registry.register(BuiltInRegistries.SOUND_EVENT, CRYSTAL_HARVEST_SOUND, CRYSTAL_HARVEST_SOUND_EVENT);
        Registry.register(BuiltInRegistries.SOUND_EVENT, CRYSTAL_AMBIENT_SOUND, CRYSTAL_AMBIENT_SOUND_EVENT);

        //Particles
        IndexedParticles.init();

        //Anvil repairs
        AnvilRepair.registerDispenserBehavior();

        //Ores Drop Experience
        SetOreExperience.set(Blocks.COPPER_ORE, UniformInt.of(1, 3));
        SetOreExperience.set(Blocks.DEEPSLATE_COPPER_ORE, UniformInt.of(1, 3));
        SetOreExperience.set(Blocks.IRON_ORE, UniformInt.of(1, 3));
        SetOreExperience.set(Blocks.DEEPSLATE_IRON_ORE, UniformInt.of(1, 3));
        SetOreExperience.set(Blocks.GOLD_ORE, UniformInt.of(2, 4));
        SetOreExperience.set(Blocks.DEEPSLATE_GOLD_ORE, UniformInt.of(2, 4));
    }

    /**
     * Loads (or reloads) the config and applies it to items.
     * Contains no registry writes, so it is safe to call after
     * registries are frozen (e.g. client started / server reload events).
     */
    public static void loadConfig() {
        Constants.LOG.info("Loading Indexed configuration...");
        config = IndexedConfig.load();
        MechanicSettings.setLocal(config.getMechanics());
        config.registerConfigListItems();
    }

    public static final ResourceLocation FISHING = id("gameplay/fishing");

    public static IndexedConfig getConfig() {
        return config;
    }

    public static final Enchantment FORGERY = new com.astrazoey.indexed.enchantments.ForgeryEnchantment();
    //Blocks
    public static final Block CRYSTAL_GLOBE = new CrystalGlobeBlock(BlockBehaviour.Properties.of().
            mapColor(DyeColor.MAGENTA).
            forceSolidOn().
            forceSolidOn().
            strength(1.5f).
            destroyTime(1.5f).
            lightLevel(CrystalGlobeBlock.STATE_TO_LUMINANCE).
            sound(SoundType.AMETHYST).
            noOcclusion()
    );

    //Sounds
    public static final ResourceLocation CRYSTAL_USE_SOUND = new ResourceLocation("indexed","use_crystal_globe");
    public static SoundEvent CRYSTAL_USE_SOUND_EVENT = SoundEvent.createVariableRangeEvent(CRYSTAL_USE_SOUND);
    public static final ResourceLocation CRYSTAL_HARVEST_SOUND = new ResourceLocation("indexed","harvest_crystal_globe");
    public static SoundEvent CRYSTAL_HARVEST_SOUND_EVENT = SoundEvent.createVariableRangeEvent(CRYSTAL_HARVEST_SOUND);
    public static final ResourceLocation CRYSTAL_AMBIENT_SOUND = new ResourceLocation("indexed","crystal_globe_ambient");
    public static SoundEvent CRYSTAL_AMBIENT_SOUND_EVENT = SoundEvent.createVariableRangeEvent(CRYSTAL_AMBIENT_SOUND);

    //Status Effects
    public static final MobEffect ENCHANTED_STATUS_EFFECT = Registry.register(BuiltInRegistries.MOB_EFFECT, new ResourceLocation(Constants.MOD_ID, "enchanted"), new EnchantedStatusEffect(MobEffectCategory.BENEFICIAL, 0xD400FF));

    //Loot Tables
    public static ResourceLocation INDEXED_LOOT = new ResourceLocation("indexed", "indexed_items");
    public static ResourceLocation INDEXED_NETHER_BRIDGE = new ResourceLocation("indexed", "indexed_nether_bridge");
    public static ResourceLocation INDEXED_OUTPOST = new ResourceLocation("indexed", "indexed_outpost");
    public static ResourceLocation INDEXED_MANSION = new ResourceLocation("indexed", "indexed_mansion");
    public static ResourceLocation INDEXED_MINESHAFT = new ResourceLocation("indexed", "indexed_mineshaft");
    public static ResourceLocation INDEXED_SHIPWRECK = new ResourceLocation("indexed", "indexed_shipwreck");
    public static ResourceLocation INDEXED_TEMPLE = new ResourceLocation("indexed", "indexed_temple");
    public static ResourceLocation INDEXED_BURIED_TREASURE = new ResourceLocation("indexed", "indexed_buried_treasure");
    public static ResourceLocation INDEXED_WATER_RUIN = new ResourceLocation("indexed", "indexed_water_ruin");
    public static ResourceLocation INDEXED_DUNGEON = new ResourceLocation("indexed", "indexed_dungeon");
    public static ResourceLocation INDEXED_STRUCTURE_BOOKS = id("indexed_structure_books");
    public static ResourceLocation SWAMP_HUT_CHEST = id("chests/swamp_hut");

    /** On hostile mobs that spawned naturally under the night sky. */
    public static final String NIGHT_SPAWN_TAG = "indexed.night_spawn";
    public static ResourceLocation INDEXED_IGLOO = new ResourceLocation("indexed", "indexed_igloo");

    //Criterion

    public static final PlayerTrigger COPY_SHELF_BOOK = trigger("copy_shelf_book");
    public static final PlayerTrigger COPY_LEVEL_FIVE = trigger("copy_level_five");
    public static final PlayerTrigger WEAR_OUT_BOOK = trigger("wear_out_book");
    public static final PlayerTrigger USE_BAIT = trigger("use_bait");
    public static final PlayerTrigger FULL_BAIT_POWER = trigger("full_bait_power");
    public static final PlayerTrigger OVERCHARGE_ITEM = trigger("overcharge_item");
    public static final PlayerTrigger ENCHANT_GOLD_BOOK = trigger("enchant_gold_book");
    public static final PlayerTrigger REPAIR_ITEM = trigger("repair_item");
    public static final PlayerTrigger USE_CRYSTAL_GLOBE = trigger("use_crystal_globe");
    public static final PlayerTrigger ENCHANTED_ADVANCEMENT = trigger("enchanted_advancement");
    public static final PlayerTrigger MULTISHOT_CROSSBOW = trigger("multishot_crossbow");
    public static final PlayerTrigger MAX_GOLD = trigger("max_gold");
    public static final PlayerTrigger MAX_KNOCKBACK = trigger("max_knockback");

    private static PlayerTrigger trigger(String name) {
        return CriteriaTriggersAccessor.indexed$register(new PlayerTrigger(new ResourceLocation(name)));
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(Constants.MOD_ID, path);
    }
}
