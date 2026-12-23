package com.astrazoey.indexed.fabric.client;

import com.astrazoey.indexed.EnchantabilityConfig;
import com.astrazoey.indexed.EnchantingType;
import com.astrazoey.indexed.EnchantingTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.Map;

public final class ClientEnchantingConfigHolder {
    private static Map<String, EnchantabilityConfig> CONFIG = Collections.emptyMap();

    public static void setConfig(Map<String, EnchantabilityConfig> map) {
        CONFIG = Map.copyOf(map);
    }

    public static EnchantabilityConfig get(Item item) {
        String id = String.valueOf(BuiltInRegistries.ITEM.getKey(item));
        EnchantabilityConfig config = CONFIG.get(id);
        if (config != null) {
            return config;
        }
        EnchantingType automatic = EnchantingTypes.automatic(new ItemStack(item));
        return automatic == null ? new EnchantabilityConfig(0, 0) : automatic.getEnchantabilityConfig();
    }
}
