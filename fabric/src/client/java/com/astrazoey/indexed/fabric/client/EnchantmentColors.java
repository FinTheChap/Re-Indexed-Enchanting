package com.astrazoey.indexed.fabric.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.Map;

/** The colour of each enchantment's book cover (built-in pack book_covers), bright enough to read. */
public final class EnchantmentColors {

    private static final int DEFAULT = 0xB060E0;

    private static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("minecraft:protection", 0x969491),
            Map.entry("minecraft:fire_protection", 0xF26A0D),
            Map.entry("minecraft:blast_protection", 0x439633),
            Map.entry("minecraft:projectile_protection", 0x969393),
            Map.entry("minecraft:feather_falling", 0x628796),
            Map.entry("minecraft:respiration", 0x28963D),
            Map.entry("minecraft:aqua_affinity", 0x2A9741),
            Map.entry("minecraft:thorns", 0xBE1725),
            Map.entry("minecraft:depth_strider", 0x3B7F96),
            Map.entry("minecraft:frost_walker", 0x4E7EC8),
            Map.entry("minecraft:binding_curse", 0xAA2135),
            Map.entry("minecraft:soul_speed", 0x96725D),
            Map.entry("minecraft:swift_sneak", 0x208A96),
            Map.entry("minecraft:sharpness", 0x0DB8A7),
            Map.entry("minecraft:smite", 0x968E7D),
            Map.entry("minecraft:bane_of_arthropods", 0xD2312D),
            Map.entry("minecraft:knockback", 0x1CA1D2),
            Map.entry("minecraft:fire_aspect", 0xB99634),
            Map.entry("minecraft:looting", 0x96193A),
            Map.entry("minecraft:sweeping", 0x26BFB0),
            Map.entry("minecraft:efficiency", 0xD1B235),
            Map.entry("minecraft:silk_touch", 0xE6DFBE),
            Map.entry("minecraft:unbreaking", 0x37A49A),
            Map.entry("minecraft:fortune", 0x35B345),
            Map.entry("minecraft:power", 0xBD8A26),
            Map.entry("minecraft:punch", 0x1D98C2),
            Map.entry("minecraft:flame", 0xCD9B2A),
            Map.entry("minecraft:infinity", 0xA69468),
            Map.entry("minecraft:luck_of_the_sea", 0x96713A),
            Map.entry("minecraft:lure", 0xC13755),
            Map.entry("minecraft:loyalty", 0x439583),
            Map.entry("minecraft:impaling", 0x439684),
            Map.entry("minecraft:riptide", 0x439684),
            Map.entry("minecraft:channeling", 0x329681),
            Map.entry("minecraft:multishot", 0xD29D36),
            Map.entry("minecraft:quick_charge", 0xC89433),
            Map.entry("minecraft:piercing", 0xD6232F),
            Map.entry("minecraft:mending", 0x4D9625),
            Map.entry("minecraft:vanishing_curse", 0xB81D3A),
            Map.entry("indexed:forgery", 0x808996)
    );

    private EnchantmentColors() {
    }

    public static int get(Enchantment enchantment) {
        return COLORS.getOrDefault(String.valueOf(BuiltInRegistries.ENCHANTMENT.getKey(enchantment)), DEFAULT);
    }
}
