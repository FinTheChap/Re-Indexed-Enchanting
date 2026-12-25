package com.finthechap.reindexed;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/** Normal Minecraft items that carry a hidden name and one of our models. */
final class Items {
    static final NamespacedKey ID = new NamespacedKey("indexed", "id");
    static final NamespacedKey TABLE_BOOK = new NamespacedKey("indexed", "table_book");
    static final String GILDED_BOOK = "gold_bound_book", VITALIS = "vitalis", CRYSTAL_GLOBE = "crystal_globe";

    private Items() {
    }

    static ItemStack gildedBook() {
        return create(Material.BOOK, GILDED_BOOK, "Gilded Book", "Gets full levels at the enchanting table");
    }

    // Echo shards have no use besides crafting, which ReIndexed#onCraft blocks for our items
    static ItemStack vitalis() {
        return create(Material.ECHO_SHARD, VITALIS, "Vitalis", "Only for show in this test version");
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

    static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.isEmpty();
    }
}
