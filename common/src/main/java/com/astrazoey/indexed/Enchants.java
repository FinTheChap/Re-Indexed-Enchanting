package com.astrazoey.indexed;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import java.util.List;
import java.util.Map;

/** Enchantment and item data helpers: 1.20.1 has no enchantment holders or data components. */
public final class Enchants {
    /** Marks books enchanted from a plain book at the table: they can't be levelled up or copied from chiseled shelves. */
    private static final String TABLE_BOOK = "indexed_table_book";
    /** On items with enchantments from the table: the levels paid for them, the most the grindstone returns. */
    private static final String TABLE_ENCHANTED = "indexed_table_enchanted";

    private Enchants() {
    }

    public static boolean is(Enchantment enchantment, TagKey<Enchantment> tag) {
        return BuiltInRegistries.ENCHANTMENT.wrapAsHolder(enchantment).is(tag);
    }

    public static List<Enchantment> in(TagKey<Enchantment> tag) {
        return BuiltInRegistries.ENCHANTMENT.stream().filter(e -> is(e, tag)).toList();
    }

    /** What the enchanting table can roll; vanilla has no tag for it yet. */
    public static List<Enchantment> inEnchantingTable() {
        return BuiltInRegistries.ENCHANTMENT.stream().filter(e -> !e.isTreasureOnly() && e.isDiscoverable()).toList();
    }

    /** What random loot can have, curses and treasure included. */
    public static List<Enchantment> onRandomLoot() {
        return BuiltInRegistries.ENCHANTMENT.stream().filter(Enchantment::isDiscoverable).toList();
    }

    /** Works for gear and enchanted books. */
    public static void add(ItemStack stack, Enchantment enchantment, int level) {
        if (stack.is(Items.ENCHANTED_BOOK)) {
            EnchantedBookItem.addEnchantment(stack, new EnchantmentInstance(enchantment, level));
        } else {
            stack.enchant(enchantment, level);
        }
    }

    /** Replaces all enchantments (vanilla's setter only adds to books). Levels of 0 and below are left out. */
    public static void set(ItemStack stack, Map<Enchantment, Integer> enchantments) {
        stack.removeTagKey(stack.is(Items.ENCHANTED_BOOK) ? EnchantedBookItem.TAG_STORED_ENCHANTMENTS : ItemStack.TAG_ENCH);
        enchantments.values().removeIf(level -> level <= 0);
        EnchantmentHelper.setEnchantments(enchantments, stack);
    }

    /** The same data on another item. */
    public static ItemStack withItem(ItemStack stack, net.minecraft.world.item.Item item) {
        ItemStack copy = new ItemStack(item, stack.getCount());
        if (stack.hasTag()) {
            copy.setTag(stack.getTag().copy());
        }
        return copy;
    }

    public static boolean isTableBook(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(TABLE_BOOK);
    }

    public static void markTableBook(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(TABLE_BOOK, true);
    }

    /** Null without enchantments from the table. */
    public static Integer tableLevelsPaid(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(TABLE_ENCHANTED) ? stack.getTag().getInt(TABLE_ENCHANTED) : null;
    }

    public static void setTableLevelsPaid(ItemStack stack, int levels) {
        stack.getOrCreateTag().putInt(TABLE_ENCHANTED, levels);
    }

    public static void clearTableLevelsPaid(ItemStack stack) {
        stack.removeTagKey(TABLE_ENCHANTED);
    }

    /** Math.ceilDiv, which Java 17 doesn't have. For positive numbers. */
    public static int ceilDiv(int a, int b) {
        return (a + b - 1) / b;
    }
}
