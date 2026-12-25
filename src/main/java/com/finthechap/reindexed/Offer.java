package com.finthechap.reindexed;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.keys.tags.EnchantmentTagKeys;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.ChiseledBookshelf;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** One button of the enchanting menu. Same rules as EnchantingTableOffer in the mod, without enchantment slots. */
record Offer(Map<Enchantment, Integer> enchantments, List<Copy> copies) {
    private static final int MAX_BOOKSHELVES = 15, MAX_LEVEL_WITHOUT_BOOK = 4, LEVEL_CHANCE = 10, WEAR_CHANCE = 35;

    record Copy(Block shelf, int slot, Enchantment enchantment) {
    }

    /** I-V: 1, 2, 5, 8, 12. Curses are free. */
    static int cost(int level, int maxLevel) {
        return Math.ceilDiv((7 + maxLevel) * level * level, maxLevel * maxLevel);
    }

    int requiredLevels() {
        int total = 0;
        for (var e : enchantments.entrySet()) {
            total += e.getKey().isCursed() ? 0 : cost(e.getValue(), e.getKey().getMaxLevel());
        }
        return Math.max(1, total);
    }

    /** Levels and lapis lazuli that are taken. */
    int price() {
        return Math.ceilDiv(requiredLevels(), 10);
    }

    /** Highest level the table can give. */
    static int maxLevel(Enchantment enchantment) {
        return enchantment.equals(Enchantment.UNBREAKING) ? 3 : enchantment.equals(Enchantment.MENDING) ? 2 : enchantment.getMaxLevel();
    }

    static boolean canEnchant(ItemStack stack) {
        return !Items.isEmpty(stack) && stack.getEnchantments().isEmpty() && !pool(stack).isEmpty();
    }

    private static List<Enchantment> pool(ItemStack stack) {
        boolean gilded = Items.id(stack).equals(Items.GILDED_BOOK);
        if (!gilded && !Items.id(stack).isEmpty()) {
            return List.of();
        }
        var registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
        var type = TypedKey.create(RegistryKey.ITEM, stack.getType().getKey());
        List<Enchantment> pool = new ArrayList<>();
        for (Enchantment e : registry.getTag(EnchantmentTagKeys.IN_ENCHANTING_TABLE).resolve(registry)) {
            var items = e.getPrimaryItems() == null ? e.getSupportedItems() : e.getPrimaryItems();
            if ((stack.getType() == Material.BOOK || items.contains(type)) && !(gilded && e.equals(Enchantment.UNBREAKING))) {
                pool.add(e);
            }
        }
        return pool;
    }

    /** The same seed and surroundings always give the same offer, so the preview matches the result. */
    static Offer roll(Block table, ItemStack stack, Random random) {
        List<Block> chiseled = new ArrayList<>();
        int bookshelves = 0;
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y <= 2; y++) {
                for (int z = -3; z <= 3; z++) {
                    Block block = table.getRelative(x, y, z);
                    boolean shelf = block.getType() == Material.CHISELED_BOOKSHELF;
                    if ((shelf || Tag.ENCHANTMENT_POWER_PROVIDER.isTagged(block.getType()))
                            && Tag.ENCHANTMENT_POWER_TRANSMITTER.isTagged(table.getRelative(x / 2, y, z / 2).getType())) {
                        if (shelf) {
                            chiseled.add(block);
                        } else {
                            bookshelves++;
                        }
                    }
                }
            }
        }
        int shelves = bookshelves + chiseled.size();
        bookshelves = Math.min(bookshelves, MAX_BOOKSHELVES);

        Map<Enchantment, Integer> picked = new LinkedHashMap<>();
        List<Copy> copies = new ArrayList<>();
        Enchantment first = weighted(pool(stack), random);
        int level = 1;
        for (int i = 0; i < bookshelves; i++) {
            if (random.nextInt(100) < LEVEL_CHANCE) {
                level++;
            }
        }
        picked.put(first, Math.min(Math.min(level, MAX_LEVEL_WITHOUT_BOOK), maxLevel(first)));

        // Shelf books are only copied to gear, so books can't be duplicated
        boolean book = stack.getType() == Material.BOOK;
        for (int i = 0; i < bookshelves && !book; i++) {
            int spot = random.nextInt(shelves);
            if (spot < chiseled.size()) {
                copyFrom(chiseled.get(spot), random.nextInt(6), stack, random, picked, copies);
            }
        }
        if (book && Items.id(stack).isEmpty()) {
            picked.replaceAll((e, l) -> Math.ceilDiv(l, 2)); // plain books get half the level
        }
        return new Offer(picked, copies);
    }

    private static Enchantment weighted(List<Enchantment> pool, Random random) {
        int roll = random.nextInt(pool.stream().mapToInt(Enchantment::getWeight).sum());
        for (Enchantment e : pool) {
            roll -= e.getWeight();
            if (roll < 0) {
                return e;
            }
        }
        throw new IllegalStateException();
    }

    private static void copyFrom(Block block, int slot, ItemStack stack, Random random, Map<Enchantment, Integer> picked, List<Copy> copies) {
        ItemStack source = ((ChiseledBookshelf) block.getState(false)).getInventory().getItem(slot);
        if (Items.isEmpty(source) || !(source.getItemMeta() instanceof EnchantmentStorageMeta meta) || meta.getPersistentDataContainer().has(Items.TABLE_BOOK)) {
            return;
        }
        List<Enchantment> valid = meta.getStoredEnchants().keySet().stream().filter(e -> e.canEnchantItem(stack)
                && picked.keySet().stream().allMatch(p -> p.equals(e) || !p.conflictsWith(e))).toList();
        if (valid.isEmpty()) {
            return;
        }
        Enchantment copied = valid.get(random.nextInt(valid.size()));
        int level = Math.min(meta.getStoredEnchantLevel(copied), maxLevel(copied));
        if (picked.getOrDefault(copied, 0) >= level) {
            return;
        }
        picked.put(copied, level);
        copies.removeIf(copy -> copy.enchantment().equals(copied));
        copies.add(new Copy(block, slot, copied));
    }

    ItemStack result(ItemStack stack) {
        if (stack.getType() != Material.BOOK) {
            ItemStack result = stack.clone();
            result.addUnsafeEnchantments(enchantments);
            return result;
        }
        ItemStack result = new ItemStack(Material.ENCHANTED_BOOK);
        result.editMeta(EnchantmentStorageMeta.class, meta -> {
            enchantments.forEach((e, level) -> meta.addStoredEnchant(e, level, true));
            if (Items.id(stack).isEmpty()) {
                meta.getPersistentDataContainer().set(Items.TABLE_BOOK, PersistentDataType.BOOLEAN, true);
            }
        });
        return result;
    }

    /** Each copied book has a chance to lose a level of the copied enchantment, and disappears with its last one. */
    void wearBooks(Random random) {
        for (Copy copy : copies) {
            if (random.nextInt(100) >= WEAR_CHANCE || !(copy.shelf().getState(false) instanceof ChiseledBookshelf shelf)) {
                continue;
            }
            ItemStack book = shelf.getInventory().getItem(copy.slot());
            if (Items.isEmpty(book) || !(book.getItemMeta() instanceof EnchantmentStorageMeta meta)) {
                continue;
            }
            int level = meta.getStoredEnchantLevel(copy.enchantment()) - 1;
            meta.removeStoredEnchant(copy.enchantment());
            if (level > 0) {
                meta.addStoredEnchant(copy.enchantment(), level, true);
            }
            book = book.clone();
            book.setItemMeta((ItemMeta) meta);
            shelf.getInventory().setItem(copy.slot(), meta.hasStoredEnchants() ? book : null);
        }
    }
}
