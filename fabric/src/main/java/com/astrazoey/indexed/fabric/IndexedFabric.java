package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Constants;
import com.astrazoey.indexed.network.ConfigS2CPayload;
import com.astrazoey.indexed.network.EnchantingPreviewS2CPayload;
import com.astrazoey.indexed.registry.IndexedItems;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;


public class IndexedFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CommonClass.init();

        // Creative tab entries
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            output.insertAfter(Items.ENCHANTING_TABLE, new ItemStack(CommonClass.CRYSTAL_GLOBE.asItem()));
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> {
            output.insertAfter(Items.BOOK, new ItemStack(IndexedItems.GOLD_BOUND_BOOK));
            output.insertAfter(Items.LAPIS_LAZULI, new ItemStack(IndexedItems.VITALIS));
        });

        // Vanilla enchantment changes (level V, exclusivity, rarity, nerfs)
        IndexedEnchantmentModifications.register();

        // Make other tools enchantable
        DefaultItemComponentEvents.MODIFY.register(context -> {
            for (var item : new net.minecraft.world.item.Item[]{Items.ELYTRA, Items.FLINT_AND_STEEL, Items.SHEARS, Items.SHIELD, Items.BRUSH}) {
                context.modify(item, builder -> builder.set(DataComponents.ENCHANTABLE, new Enchantable(1)));
            }
        });

        // Repair materials besides Vitalis
        DefaultItemComponentEvents.MODIFY.register(context -> {
            setRepairItem(context, Items.NETHERITE_SCRAP, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE,
                    Items.NETHERITE_HOE, Items.NETHERITE_SHOVEL, Items.NETHERITE_SPEAR, Items.NETHERITE_HELMET,
                    Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
            setRepairItem(context, Items.PRISMARINE_SHARD, Items.TRIDENT);
            setRepairItem(context, Items.STRING, Items.BOW, Items.CROSSBOW, Items.FISHING_ROD);
        });

        // Chainmail: 1 more armor point per piece
        DefaultItemComponentEvents.MODIFY.register(context -> {
            if (!MechanicSettings.startup().chainmail_bonus) {
                return;
            }
            for (Item item : new Item[]{Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS}) {
                context.modify(item, builder -> builder.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(
                        builder.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                                .map(entry -> !entry.attribute().is(Attributes.ARMOR) ? entry : new ItemAttributeModifiers.Entry(entry.attribute(),
                                        new AttributeModifier(entry.modifier().id(), entry.modifier().amount() + 1, entry.modifier().operation()),
                                        entry.slot(), entry.display()))
                                .toList())));
            }
        });

        net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions.register(SettingCondition.TYPE);

        // Loot table injection
        registerLootTableModifications();
        // Tiered chest gear + enchanted chest gear (config: loot_*)
        IndexedChestLoot.register();
        // Structure-specific enchanted books
        StructureBooks.register();

        // Config reload on server events
        Identifier identifier = Identifier.parse(Constants.MOD_ID);
        ServerLifecycleEvents.SERVER_STARTING.register(identifier, callbacks -> {
            Constants.LOG.info("Server starting. Loading config.");
            initializeConfig();
        });

        ServerLifecycleEvents.START_DATA_PACK_RELOAD.register(identifier, (server, serverResourceManager) -> {
            Constants.LOG.info("Server data pack reload. Loading config.");
            initializeConfig();
        });

        // Dev-only sanity checks (/indexeddebug), never registered in a normal install
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) {
            net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register(
                    (dispatcher, registryAccess, environment) -> IndexedDebugCommand.register(dispatcher));
        }

        // Config sync networking
        PayloadTypeRegistry.clientboundPlay().register(ConfigS2CPayload.ID, ConfigS2CPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EnchantingPreviewS2CPayload.ID, EnchantingPreviewS2CPayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            Constants.LOG.info("Server player join. Sending config to player.");
            ServerPlayNetworking.send(player, ConfigS2CPayload.fromConfig(CommonClass.getConfig()));
        });

        // /reload re-reads config/indexed.json (START_DATA_PACK_RELOAD above); resend it to everyone online
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register(identifier, (server, serverResourceManager, success) -> {
            sendConfig(server);
        });
    }

    public static void sendConfig(net.minecraft.server.MinecraftServer server) {
        ConfigS2CPayload payload = ConfigS2CPayload.fromConfig(CommonClass.getConfig());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static void setRepairItem(DefaultItemComponentEvents.ModifyContext context, Item material, Item... gear) {
        for (Item item : gear) {
            context.modify(item, builder -> builder.set(DataComponents.REPAIRABLE, new Repairable(HolderSet.direct(material.builtInRegistryHolder()))));
        }
    }

    private static void initializeConfig() {
        CommonClass.loadConfig();
    }

    private static void addLootTable(LootTable.Builder tableBuilder, HolderLookup.Provider registries, ResourceKey<LootTable> lootTableKey) {
        var lootTableHolder = registries.lookupOrThrow(Registries.LOOT_TABLE).getOrThrow(lootTableKey);
        LootPool.Builder poolBuilder = LootPool.lootPool()
                .add(NestedLootTable.lootTableReference(lootTableHolder));
        tableBuilder.pool(poolBuilder.build());
    }

    private static void registerLootTableModifications() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (BuiltInLootTables.END_CITY_TREASURE.equals(key) ||
                    BuiltInLootTables.ABANDONED_MINESHAFT.equals(key) ||
                    BuiltInLootTables.STRONGHOLD_LIBRARY.equals(key) ||
                    BuiltInLootTables.BASTION_TREASURE.equals(key) ||
                    BuiltInLootTables.WOODLAND_MANSION.equals(key) ||
                    BuiltInLootTables.NETHER_BRIDGE.equals(key) ||
                    BuiltInLootTables.PILLAGER_OUTPOST.equals(key) ||
                    BuiltInLootTables.SIMPLE_DUNGEON.equals(key) ||
                    BuiltInLootTables.RUINED_PORTAL.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_LOOT);
            }

            // The rest are books
            if (!MechanicSettings.get().structure_books) {
                return;
            }

            if (BuiltInLootTables.NETHER_BRIDGE.equals(key) || BuiltInLootTables.BASTION_OTHER.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_NETHER_BRIDGE);
            }

            if (BuiltInLootTables.PILLAGER_OUTPOST.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_OUTPOST);
            }

            if (BuiltInLootTables.IGLOO_CHEST.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_IGLOO);
            }

            if (BuiltInLootTables.WOODLAND_MANSION.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_MANSION);
            }

            if (BuiltInLootTables.ABANDONED_MINESHAFT.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_MINESHAFT);
            }

            if (BuiltInLootTables.SHIPWRECK_TREASURE.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_SHIPWRECK);
            }

            if (BuiltInLootTables.BURIED_TREASURE.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_BURIED_TREASURE);
            }

            if (BuiltInLootTables.UNDERWATER_RUIN_BIG.equals(key) ||
                    BuiltInLootTables.UNDERWATER_RUIN_SMALL.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_WATER_RUIN);
            }

            if (BuiltInLootTables.JUNGLE_TEMPLE.equals(key) ||
                    BuiltInLootTables.DESERT_PYRAMID.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_TEMPLE);
            }

            if (BuiltInLootTables.SIMPLE_DUNGEON.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_DUNGEON);
            }

            if (BuiltInLootTables.RUINED_PORTAL.equals(key) || BuiltInLootTables.END_CITY_TREASURE.equals(key)) {
                addLootTable(tableBuilder, registries, CommonClass.INDEXED_STRUCTURE_BOOKS);
            }
        });
    }
}
