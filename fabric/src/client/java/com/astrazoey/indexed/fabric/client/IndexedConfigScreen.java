package com.astrazoey.indexed.fabric.client;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.IndexedConfig;
import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.fabric.IndexedFabric;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.util.function.Consumer;

/** Settings of config/indexed.json, except its long lists (slots per item, globe fuel, loot tiers). */
public class IndexedConfigScreen extends OptionsSubScreen {

    private final IndexedConfig config = CommonClass.getConfig();

    public IndexedConfigScreen(Screen parent) {
        super(parent, Minecraft.getInstance().options, Component.translatable("indexed.config.title"));
    }

    @Override
    protected void addOptions() {
        if (this.minecraft.level != null && !this.minecraft.hasSingleplayerServer()) {
            header(Component.translatable("indexed.config.remote"));
        }
        section("table", toggle("new_enchanting_table"), percent("bookshelf_level_chance"), toggle("shelf_copies"), toggle("level_five_needs_book"),
                percent("book_wear_chance"), percent("dnt_book_wear_chance"), toggle("weak_table_books"));
        section("anvil", toggle("new_anvil_costs"), number("anvil_max_cost", 1, 100, ""), number("forgery_discount", 0, 20, ""), toggle("material_repairs"),
                toggle("anvil_block_repair"));
        section("grindstone", toggle("new_grindstone"), percent("grindstone_durability_cost"), percent("grindstone_xp"), percent("grindstone_table_xp"));
        section("loot", toggle("structure_books"), percent("structure_book_chance"), toggle("swamp_hut_chest"), toggle("stronghold_display"),
                toggle("loot_gear", this.config.isLootGearEnabled(), this.config::setLootGearEnabled),
                number("loot_gear_chance", Math.round(this.config.getLootGearChanceMultiplier() * 100), 0, 500, "%", v -> this.config.setLootGearChanceMultiplier(v / 100F)),
                number("loot_enchant_chance", Math.round(this.config.getLootEnchantChanceMultiplier() * 100), 0, 500, "%", v -> this.config.setLootEnchantChanceMultiplier(v / 100F)));
        section("fishing", toggle("new_fishing"), toggle("bait_power"), toggle("fishing_weather_boost"));
        section("xp", toggle("linear_xp", this.config.isEnableLinearXp(), this.config::setEnableLinearXp),
                number("linear_xp_amount", this.config.getLinearXpAmount(), 1, 200, "", this.config::setLinearXpAmount),
                toggle("natural_sculk_xp"), toggle("night_xp"), number("night_xp_multiplier", 1, 10, "x"), toggle("xp_bottle_recipes"), toggle("netherite_scrap_recipe"));
        section("combat", toggle("varied_mob_gear"), percent("armor_trim_chance"), percent("skeleton_melee_chance"), toggle("higher_drop_chance"),
                percent("mob_drop_chance"), toggle("chainmail_bonus"), toggle("blast_protection_change"));
        section("balance", toggle("enchantment_nerfs", this.config.isEnableEnchantmentNerfs(), this.config::setEnableEnchantmentNerfs),
                toggle("villager_nerfs", this.config.isEnableVillagerNerfs(), this.config::setEnableVillagerNerfs),
                toggle("dnt_compat", this.config.isEnableDntCompat(), this.config::setEnableDntCompat));
        section("client", toggle("extra_tooltips"), toggle("shelf_overlay"), toggle("coloured_letters"));
    }

    private void header(Component text) {
        this.list.addSmall(new StringWidget(310, 20, text, this.font), null);
    }

    private void section(String name, OptionInstance<?>... options) {
        header(Component.translatable("indexed.config.section." + name));
        this.list.addSmall(options);
    }

    private OptionInstance<Boolean> toggle(String field) {
        return toggle(field, (boolean) read(field), value -> write(field, value));
    }

    private static OptionInstance<Boolean> toggle(String name, boolean value, Consumer<Boolean> setter) {
        return OptionInstance.createBoolean("indexed.config." + name, OptionInstance.cachedConstantTooltip(Component.translatable("indexed.config." + name + ".tooltip")), value, setter::accept);
    }

    private OptionInstance<Integer> percent(String field) {
        return number(field, 0, 100, "%");
    }

    private OptionInstance<Integer> number(String field, int min, int max, String unit) {
        return number(field, (int) read(field), min, max, unit, value -> write(field, value));
    }

    private static OptionInstance<Integer> number(String name, int value, int min, int max, String unit, Consumer<Integer> setter) {
        return new OptionInstance<>("indexed.config." + name, OptionInstance.cachedConstantTooltip(Component.translatable("indexed.config." + name + ".tooltip")),
                (caption, v) -> Options.genericValueLabel(caption, Component.literal(v + unit)), new OptionInstance.IntRange(min, max), Math.clamp(value, min, max), setter::accept);
    }

    private static Field field(String name) throws ReflectiveOperationException {
        return MechanicSettings.class.getField(name);
    }

    private Object read(String name) {
        try {
            return field(name).get(this.config.getMechanics());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void write(String name, Object value) {
        try {
            field(name).set(this.config.getMechanics(), value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void removed() {
        super.removed();
        this.config.save();
        var server = this.minecraft.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> IndexedFabric.sendConfig(server));
        }
    }
}
