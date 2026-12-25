package com.finthechap.reindexed;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Normal Minecraft items that carry a hidden name and one of our models. */
final class Items {
    static final NamespacedKey ID = new NamespacedKey("indexed", "id");
    static final NamespacedKey TABLE_BOOK = new NamespacedKey("indexed", "table_book");
    /** The levels paid for enchantments from the enchanting table, for the grindstone. */
    static final NamespacedKey TABLE_LEVELS = new NamespacedKey("indexed", "table_levels");
    static final String GILDED_BOOK = "gold_bound_book", VITALIS = "vitalis", CRYSTAL_GLOBE = "crystal_globe";

    private Items() {
    }

    static ItemStack gildedBook() {
        return create(Material.BOOK, GILDED_BOOK, "Gilded Book", "Gets full levels at the enchanting table");
    }

    // Echo shards have no use besides crafting, which ReIndexed#onCraft blocks for our items
    static ItemStack vitalis() {
        return create(Material.ECHO_SHARD, VITALIS, "Vitalis", "Repairs gear in an anvil, without levels");
    }

    static ItemStack crystalGlobe() {
        return create(Material.ECHO_SHARD, CRYSTAL_GLOBE, "Crystal Globe", "Place it, then use an enchanted item on it");
    }

    private static ItemStack create(Material base, String id, String name, String hint) {
        ItemStack stack = new ItemStack(base);
        stack.editMeta(meta -> {
            meta.itemName(Component.text(name));
            meta.lore(List.of(line(hint, NamedTextColor.GRAY)));
            meta.setItemModel(new NamespacedKey("indexed", id));
            meta.getPersistentDataContainer().set(ID, PersistentDataType.STRING, id);
        });
        return stack;
    }

    static Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    /** Our id, or an empty string for any other item. */
    static String id(ItemStack stack) {
        return stack == null || !stack.hasItemMeta() ? "" : stack.getItemMeta().getPersistentDataContainer().getOrDefault(ID, PersistentDataType.STRING, "");
    }

    /** Items from an older version of the plugin get the current description, so they stack with new ones. */
    static boolean updateHint(ItemStack stack) {
        ItemStack current = id(stack).equals(VITALIS) ? vitalis() : null;
        if (current == null || current.lore().equals(stack.lore())) {
            return false;
        }
        stack.lore(current.lore());
        return true;
    }

    /** Works for gear and enchanted books. Can be changed without changing the item. */
    static Map<Enchantment, Integer> enchantments(ItemStack stack) {
        if (isEmpty(stack) || !stack.hasItemMeta()) {
            return new LinkedHashMap<>();
        }
        return new LinkedHashMap<>(stack.getItemMeta() instanceof EnchantmentStorageMeta meta ? meta.getStoredEnchants() : stack.getEnchantments());
    }

    /** Replaces all enchantments. */
    static void setEnchantments(ItemStack stack, Map<Enchantment, Integer> enchantments) {
        if (stack.getItemMeta() instanceof EnchantmentStorageMeta meta) {
            Set.copyOf(meta.getStoredEnchants().keySet()).forEach(meta::removeStoredEnchant);
            enchantments.forEach((e, level) -> meta.addStoredEnchant(e, level, true));
            stack.setItemMeta(meta);
        } else {
            stack.removeEnchantments();
            stack.addUnsafeEnchantments(enchantments);
        }
    }

    static boolean isMarked(ItemStack stack, NamespacedKey key) {
        return !isEmpty(stack) && stack.getPersistentDataContainer().has(key);
    }

    static int marked(ItemStack stack, NamespacedKey key) {
        return stack.getPersistentDataContainer().getOrDefault(key, PersistentDataType.INTEGER, 0);
    }

    static void mark(ItemStack stack, NamespacedKey key, int value) {
        stack.editPersistentDataContainer(data -> data.set(key, PersistentDataType.INTEGER, value));
    }

    /** Plain books from the enchanting table can't be copied from shelves or levelled up in an anvil. */
    static boolean isTableBook(ItemStack stack) {
        return isMarked(stack, TABLE_BOOK);
    }

    static void markTableBook(ItemStack stack) {
        stack.editPersistentDataContainer(data -> data.set(TABLE_BOOK, PersistentDataType.BOOLEAN, true));
    }

    /** Once the enchantments are gone. */
    static void unmark(ItemStack stack) {
        if (isMarked(stack, TABLE_BOOK) || isMarked(stack, TABLE_LEVELS)) {
            stack.editPersistentDataContainer(data -> {
                data.remove(TABLE_BOOK);
                data.remove(TABLE_LEVELS);
            });
        }
    }

    static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.isEmpty();
    }
}
