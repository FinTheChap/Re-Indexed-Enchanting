package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.loot.LootDrops;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootDataType;
import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Constants;
import com.astrazoey.indexed.network.ConfigS2CPayload;
import com.astrazoey.indexed.registry.IndexedItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraft.world.level.storage.loot.LootTable;


public class IndexedFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CommonClass.init();

        // Creative tab entries
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            output.addAfter(Items.ENCHANTING_TABLE, new ItemStack(CommonClass.CRYSTAL_GLOBE.asItem()));
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(output -> {
            output.addAfter(Items.BOOK, new ItemStack(IndexedItems.GOLD_BOUND_BOOK));
            output.addAfter(Items.LAPIS_LAZULI, new ItemStack(IndexedItems.VITALIS));
        });

        // Loads a recipe only while its switch in the config is on
        ResourceConditions.register(CommonClass.id("setting"), json -> MechanicSettings.get().isRecipeOn(GsonHelper.getAsString(json, "setting")));

        // Loot table injection
        registerLootTableModifications();
        // Tiered chest gear + enchanted chest gear (config: loot_*)
        IndexedChestLoot.register();
        // Structure-specific enchanted books
        StructureBooks.register();

        // Config reload on server events
        ResourceLocation identifier = new ResourceLocation(Constants.MOD_ID);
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
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            Constants.LOG.info("Server player join. Sending config to player.");
            sendConfig(player);
        });

        // /reload re-reads config/indexed.json (START_DATA_PACK_RELOAD above); resend it to everyone online
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register(identifier, (server, serverResourceManager, success) -> {
            sendConfig(server);
        });
    }

    public static void sendConfig(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendConfig(player);
        }
    }

    private static void sendConfig(ServerPlayer player) {
        ServerPlayNetworking.send(player, ConfigS2CPayload.ID, ConfigS2CPayload.fromConfig(CommonClass.getConfig()).write(PacketByteBufs.create()));
    }

    private static void initializeConfig() {
        CommonClass.loadConfig();
    }

    private static void addLootTable(LootTable.Builder tableBuilder, ResourceLocation lootTableKey) {
        LootPool.Builder poolBuilder = LootPool.lootPool()
                .add(LootTableReference.lootTableReference(lootTableKey));
        tableBuilder.pool(poolBuilder.build());
    }

    private static void registerLootTableModifications() {
        LootTableEvents.ALL_LOADED.register((resourceManager, lootManager) -> lootManager.getKeys(LootDataType.TABLE)
                .forEach(id -> LootDrops.IDS.put(lootManager.getLootTable(id), id)));
        LootTableEvents.MODIFY.register((resourceManager, lootManager, key, tableBuilder, source) -> {
            if (BuiltInLootTables.END_CITY_TREASURE.equals(key) ||
                    BuiltInLootTables.ABANDONED_MINESHAFT.equals(key) ||
                    BuiltInLootTables.STRONGHOLD_LIBRARY.equals(key) ||
                    BuiltInLootTables.BASTION_TREASURE.equals(key) ||
                    BuiltInLootTables.WOODLAND_MANSION.equals(key) ||
                    BuiltInLootTables.NETHER_BRIDGE.equals(key) ||
                    BuiltInLootTables.PILLAGER_OUTPOST.equals(key) ||
                    BuiltInLootTables.SIMPLE_DUNGEON.equals(key) ||
                    BuiltInLootTables.RUINED_PORTAL.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_LOOT);
            }

            // The rest are books
            if (!MechanicSettings.get().structure_books) {
                return;
            }

            if (BuiltInLootTables.NETHER_BRIDGE.equals(key) || BuiltInLootTables.BASTION_OTHER.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_NETHER_BRIDGE);
            }

            if (BuiltInLootTables.PILLAGER_OUTPOST.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_OUTPOST);
            }

            if (BuiltInLootTables.IGLOO_CHEST.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_IGLOO);
            }

            if (BuiltInLootTables.WOODLAND_MANSION.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_MANSION);
            }

            if (BuiltInLootTables.ABANDONED_MINESHAFT.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_MINESHAFT);
            }

            if (BuiltInLootTables.SHIPWRECK_TREASURE.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_SHIPWRECK);
            }

            if (BuiltInLootTables.BURIED_TREASURE.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_BURIED_TREASURE);
            }

            if (BuiltInLootTables.UNDERWATER_RUIN_BIG.equals(key) ||
                    BuiltInLootTables.UNDERWATER_RUIN_SMALL.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_WATER_RUIN);
            }

            if (BuiltInLootTables.JUNGLE_TEMPLE.equals(key) ||
                    BuiltInLootTables.DESERT_PYRAMID.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_TEMPLE);
            }

            if (BuiltInLootTables.SIMPLE_DUNGEON.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_DUNGEON);
            }

            if (BuiltInLootTables.RUINED_PORTAL.equals(key) || BuiltInLootTables.END_CITY_TREASURE.equals(key)) {
                addLootTable(tableBuilder, CommonClass.INDEXED_STRUCTURE_BOOKS);
            }
        });
    }
}
