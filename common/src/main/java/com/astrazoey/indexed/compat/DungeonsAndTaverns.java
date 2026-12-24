package com.astrazoey.indexed.compat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Optional compatibility with Dungeons and Taverns (mod id {@code mr_dungeons_andtaverns}, also shipped as a datapack).
 * <p>
 * D&T is never a compile or runtime dependency: its enchantments are only referred to by registry key, so everything
 * here is inert when D&T isn't installed. All D&T enchantments are loot-only (tag {@code indexed:loot_only}): the enchanting
 * table never rolls them, it can only copy them from books in chiseled bookshelves to gear.
 */
public final class DungeonsAndTaverns {

    /** Registry namespace of all D&T enchantments (the mod id differs: {@code mr_dungeons_andtaverns}). */
    public static final String NAMESPACE = "nova_structures";

    public static final ResourceKey<Enchantment> AERIALS_BANE = key("aerials_bane");
    public static final ResourceKey<Enchantment> ANTIDOTE = key("antidote");
    public static final ResourceKey<Enchantment> CONDUCTIVITY_CURSE = key("conductivity_curse");
    /** D&T's internal "Bug Enchant": a marker whose level encodes a replacement enchantment. Never modified. */
    public static final ResourceKey<Enchantment> FUNCTION_ONLY = key("function_only");
    public static final ResourceKey<Enchantment> GHASTED = key("ghasted");
    public static final ResourceKey<Enchantment> GRAVITY = key("gravity");
    public static final ResourceKey<Enchantment> HYDRO_VEIL = key("hydro_veil");
    public static final ResourceKey<Enchantment> ILLAGERS_BANE = key("illagers_bane");
    /** "Tri-Shot" (bow multishot). */
    public static final ResourceKey<Enchantment> TRI_SHOT = key("multishot");
    public static final ResourceKey<Enchantment> OUTREACH = key("outreach");
    public static final ResourceKey<Enchantment> PHOTOSYNTHESIS = key("photosynthesis");
    /** "Blowthrough" (bow piercing). */
    public static final ResourceKey<Enchantment> BLOWTHROUGH = key("piercing");
    /** "Might" (crossbow damage). */
    public static final ResourceKey<Enchantment> MIGHT = key("power");
    public static final ResourceKey<Enchantment> SPITEFUL = key("spiteful");
    public static final ResourceKey<Enchantment> SWIFT_SOAR = key("swift_soar");
    public static final ResourceKey<Enchantment> TRAVELER = key("traveler");
    public static final ResourceKey<Enchantment> WAX_WINGS = key("wax_wings");
    public static final ResourceKey<Enchantment> WITHER_COATED = key("wither_coated");

    private DungeonsAndTaverns() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NAMESPACE, path);
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, id(path));
    }

    public static boolean isDntEnchantment(ResourceKey<Enchantment> key) {
        return NAMESPACE.equals(key.location().getNamespace());
    }
}
