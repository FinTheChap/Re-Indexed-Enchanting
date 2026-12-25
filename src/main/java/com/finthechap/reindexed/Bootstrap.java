package com.finthechap.reindexed;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.set.RegistrySet;

import java.util.Set;

/** Raises vanilla enchantments to level V before the server loads them, and lets them be combined, like the mod. */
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
    }
}
