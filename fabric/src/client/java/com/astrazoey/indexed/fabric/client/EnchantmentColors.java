package com.astrazoey.indexed.fabric.client;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.Map;

/** The colour of each enchantment's book cover (textures/item/enchanted_book). */
public final class EnchantmentColors {

    private static final int DEFAULT = 0xB060E0;

    private static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("minecraft:protection", 0x4F7FD9),
            Map.entry("minecraft:fire_protection", 0xE0702A),
            Map.entry("minecraft:blast_protection", 0x8A8F3A),
            Map.entry("minecraft:projectile_protection", 0x7FA8C9),
            Map.entry("minecraft:feather_falling", 0xD8DCE6),
            Map.entry("minecraft:respiration", 0x3FB6D6),
            Map.entry("minecraft:aqua_affinity", 0x2A8FC0),
            Map.entry("minecraft:thorns", 0x3F8A3A),
            Map.entry("minecraft:depth_strider", 0x1F5FAE),
            Map.entry("minecraft:frost_walker", 0x9FE0F5),
            Map.entry("minecraft:binding_curse", 0x3A1420),
            Map.entry("minecraft:soul_speed", 0x6B4A34),
            Map.entry("minecraft:swift_sneak", 0x0F5A63),
            Map.entry("minecraft:sharpness", 0xC9CCD4),
            Map.entry("minecraft:smite", 0xF2D24A),
            Map.entry("minecraft:bane_of_arthropods", 0x7A2F4A),
            Map.entry("minecraft:knockback", 0xA86A3A),
            Map.entry("minecraft:fire_aspect", 0xD8431F),
            Map.entry("minecraft:looting", 0x2FAE5A),
            Map.entry("minecraft:sweeping_edge", 0xB0A0D8),
            Map.entry("minecraft:efficiency", 0xF0B428),
            Map.entry("minecraft:silk_touch", 0xF5EAF7),
            Map.entry("minecraft:unbreaking", 0x5A5F70),
            Map.entry("minecraft:fortune", 0x1FB8A0),
            Map.entry("minecraft:power", 0xA83232),
            Map.entry("minecraft:punch", 0x8F5FC0),
            Map.entry("minecraft:flame", 0xFF8A1F),
            Map.entry("minecraft:infinity", 0x6A2FD0),
            Map.entry("minecraft:luck_of_the_sea", 0x5FC06A),
            Map.entry("minecraft:lure", 0x2F7F8F),
            Map.entry("minecraft:loyalty", 0x3F6FD0),
            Map.entry("minecraft:impaling", 0x2F9A8A),
            Map.entry("minecraft:riptide", 0x1F7FD8),
            Map.entry("minecraft:channeling", 0xE8E04A),
            Map.entry("minecraft:multishot", 0xB86FD0),
            Map.entry("minecraft:quick_charge", 0xE09A5A),
            Map.entry("minecraft:piercing", 0x9AA4B0),
            Map.entry("minecraft:density", 0x454A55),
            Map.entry("minecraft:breach", 0xC0703F),
            Map.entry("minecraft:wind_burst", 0xBFE8DC),
            Map.entry("minecraft:lunge", 0xC4A13A),
            Map.entry("minecraft:mending", 0x8FE03A),
            Map.entry("minecraft:vanishing_curse", 0x2A1838),
            Map.entry("indexed:forgery", 0xD0A030),
            Map.entry("nova_structures:aerials_bane", 0x6FA8E8),
            Map.entry("nova_structures:antidote", 0x6FD07A),
            Map.entry("nova_structures:conductivity_curse", 0x3D3010),
            Map.entry("nova_structures:ghasted", 0xE8E8EE),
            Map.entry("nova_structures:gravity", 0x3A2F7A),
            Map.entry("nova_structures:hydro_veil", 0x2F6FB8),
            Map.entry("nova_structures:illagers_bane", 0x7F8F90),
            Map.entry("nova_structures:multishot", 0xD06F9F),
            Map.entry("nova_structures:outreach", 0xB0884F),
            Map.entry("nova_structures:photosynthesis", 0x5FB82F),
            Map.entry("nova_structures:piercing", 0x6F8FAE),
            Map.entry("nova_structures:power", 0x8F1F3F),
            Map.entry("nova_structures:spiteful", 0x6F1F6F),
            Map.entry("nova_structures:swift_soar", 0xA8D0F0),
            Map.entry("nova_structures:traveler", 0x9F7040),
            Map.entry("nova_structures:wax_wings", 0xF0C86A),
            Map.entry("nova_structures:wither_coated", 0x303038)
    );

    private EnchantmentColors() {
    }

    public static int get(Holder<Enchantment> enchantment) {
        return COLORS.getOrDefault(enchantment.getRegisteredName(), DEFAULT);
    }
}
