package com.finthechap.reindexed;

import io.papermc.paper.datapack.DatapackRegistrar;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.set.RegistrySet;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Set;

/**
 * Runs before the server loads its data: raises vanilla enchantments to level V and lets them be combined, like the mod,
 * and adds our datapacks.
 */
public final class Bootstrap implements PluginBootstrap {
    private static final Set<String> UNCHANGED = Set.of("fortune", "silk_touch", "binding_curse", "vanishing_curse");

    @Override
    public void bootstrap(BootstrapContext context) {
        context.getLifecycleManager().registerEventHandler(RegistryEvents.ENCHANTMENT.entryAdd().newHandler(event -> {
            String name = event.key().key().value();
            if (!event.key().key().namespace().equals("minecraft") || name.equals("silk_touch") || name.endsWith("_curse")) {
                return;
            }
            event.builder().maxLevel(Math.max(5, event.builder().maxLevel()));
            if (!UNCHANGED.contains(name)) {
                event.builder().exclusiveWith(RegistrySet.keySet(RegistryKey.ENCHANTMENT));
            }
        }));
        // The settings aren't loaded yet, and don't exist at the first start: everything is on by default
        YamlConfiguration config = YamlConfiguration.loadConfiguration(context.getDataDirectory().resolve("config.yml").toFile());
        context.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY, event -> {
            addPack(event.registrar(), "base");
            for (String setting : List.of("forgery", "balance", "higher-levels")) {
                if (config.getBoolean("enchantments." + setting, true)) {
                    addPack(event.registrar(), setting.replace('-', '_'));
                }
            }
            if (config.getBoolean("advancements", true)) {
                addPack(event.registrar(), "advancements");
            }
            if (config.getBoolean("librarians.enabled", true)) {
                addPack(event.registrar(), "villagers");
            }
            if (config.getBoolean("structures.books", true)) {
                addPack(event.registrar(), "trail_ruins");
            }
            if (config.getBoolean("recipes.xp-bottles", true)) {
                addPack(event.registrar(), "xp_bottles");
            }
            if (config.getBoolean("recipes.netherite-scrap", true)) {
                addPack(event.registrar(), "netherite_scrap");
            }
        });
    }

    private static void addPack(DatapackRegistrar registrar, String name) {
        try {
            registrar.discoverPack(Bootstrap.class.getResource("/datapack/" + name).toURI(), name, pack -> pack.autoEnableOnServerStart(true));
        } catch (IOException | URISyntaxException e) {
            throw new IllegalStateException("Could not load the datapack " + name, e);
        }
    }
}
