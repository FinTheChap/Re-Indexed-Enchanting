package com.astrazoey.indexed;

import net.minecraft.util.Mth;
import com.google.gson.Gson;

/**
 * The "mechanics" part of config/indexed.json: a switch for each feature, and its numbers. Chances are percentages.
 * The server's settings are sent to its players (ConfigS2CPayload); the client settings at the end are always local.
 */
public class MechanicSettings {

    // Enchanting table
    public boolean new_enchanting_table = true;
    public int bookshelf_level_chance = 10;
    public boolean shelf_copies = true;
    public int book_wear_chance = 35;
    public int dnt_book_wear_chance = 100;
    public boolean level_five_needs_book = true;
    public boolean weak_table_books = true;

    // Anvil and grindstone
    public boolean new_anvil_costs = true;
    public int anvil_max_cost = 30;
    public int forgery_discount = 5;
    public boolean material_repairs = true;
    public boolean anvil_block_repair = true;
    public boolean new_grindstone = true;
    public int grindstone_durability_cost = 25;
    public int grindstone_xp = 20;
    public int grindstone_table_xp = 10;

    // Loot and structures
    public boolean structure_books = true;
    public int structure_book_chance = 50;
    public boolean swamp_hut_chest = true;
    public boolean stronghold_display = true;

    // Fishing
    public boolean new_fishing = true;
    public boolean bait_power = true;
    public boolean fishing_weather_boost = true;

    // XP
    public boolean natural_sculk_xp = true;
    public boolean night_xp = true;
    public int night_xp_multiplier = 2;
    public boolean xp_bottle_recipes = true;
    public boolean netherite_scrap_recipe = true;

    // Combat
    public boolean varied_mob_gear = true;
    public int armor_trim_chance = 25;
    public int skeleton_melee_chance = 10;
    /** Read once at startup, see {@link #startup}. */
    public boolean higher_drop_chance = true;
    public int mob_drop_chance = 15;
    /** Read once at startup. */
    public boolean chainmail_bonus = true;
    public boolean blast_protection_change = true;

    // Client only
    public boolean extra_tooltips = true;
    public boolean shelf_overlay = true;
    public boolean coloured_letters = true;

    private static final Gson GSON = new Gson();
    private static volatile MechanicSettings local = new MechanicSettings();
    private static volatile MechanicSettings synced;
    private static MechanicSettings startup;

    /** This side's own config. Right for anything that runs on the server, and for the client only settings. */
    public static MechanicSettings get() {
        return local;
    }

    /** On the client, the settings of the server it is connected to. */
    public static MechanicSettings forSide(boolean clientSide) {
        MechanicSettings fromServer = synced;
        return clientSide && fromServer != null ? fromServer : local;
    }

    /** As they were when the game started, for things that can't change while it runs. Can be used before the config is loaded. */
    public static synchronized MechanicSettings startup() {
        if (startup == null) {
            startup = IndexedConfig.readMechanics();
        }
        return startup;
    }

    static void setLocal(MechanicSettings settings) {
        local = settings;
    }

    /** Null once disconnected. */
    public static void setSynced(String json) {
        synced = json == null ? null : GSON.fromJson(json, MechanicSettings.class).clamp();
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    /** Whether a recipe that depends on the switch {@code name} (indexed:setting condition) is on. */
    public boolean isRecipeOn(String name) {
        return switch (name) {
            case "xp_bottle_recipes" -> xp_bottle_recipes;
            case "netherite_scrap_recipe" -> netherite_scrap_recipe;
            default -> throw new IllegalArgumentException("Unknown Indexed recipe setting: " + name);
        };
    }

    MechanicSettings clamp() {
        bookshelf_level_chance = percent(bookshelf_level_chance);
        book_wear_chance = percent(book_wear_chance);
        dnt_book_wear_chance = percent(dnt_book_wear_chance);
        anvil_max_cost = Mth.clamp(anvil_max_cost, 1, 100);
        forgery_discount = Mth.clamp(forgery_discount, 0, 20);
        grindstone_durability_cost = percent(grindstone_durability_cost);
        grindstone_xp = percent(grindstone_xp);
        grindstone_table_xp = percent(grindstone_table_xp);
        structure_book_chance = percent(structure_book_chance);
        night_xp_multiplier = Mth.clamp(night_xp_multiplier, 1, 10);
        armor_trim_chance = percent(armor_trim_chance);
        skeleton_melee_chance = percent(skeleton_melee_chance);
        mob_drop_chance = percent(mob_drop_chance);
        return this;
    }

    private static int percent(int value) {
        return Mth.clamp(value, 0, 100);
    }
}
