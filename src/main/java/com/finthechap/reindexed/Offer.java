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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * One button of the enchanting menu. Same rules as EnchantingTableOffer in the mod.
 *
 * @param enchantments what you pay for
 * @param given what you get: more with the Enchanted effect
 */
record Offer(Map<Enchantment, Integer> enchantments, Map<Enchantment, Integer> given, List<Copy> copies) {
    private static final int MAX_BOOKSHELVES = 15, MAX_LEVEL_WITHOUT_BOOK = 4, LEVEL_CHANCE = 10, WEAR_CHANCE = 35;

    record Copy(Block shelf, int slot, Enchantment enchantment) {
    }

    /** I-V: 1, 2, 5, 8, 12. Curses are free. */
    static int cost(int level, int maxLevel) {
        return Math.ceilDiv((7 + maxLevel) * level * level, maxLevel * maxLevel);
    }

    static int total(Map<Enchantment, Integer> enchantments) {
        return enchantments.entrySet().stream().mapToInt(e -> e.getKey().isCursed() ? 0 : cost(e.getValue(), e.getKey().getMaxLevel())).sum();
    }

    int requiredLevels() {
        return Math.max(1, total(enchantments));
    }

    /** Levels and lapis lazuli that are taken. */
    int price() {
        return Math.ceilDiv(requiredLevels(), 10);
    }

    /** Highest level the table can give. */
    static int maxLevel(Enchantment enchantment) {
        return enchantment.equals(Enchantments.forgery()) ? 1 : enchantment.equals(Enchantment.UNBREAKING) ? 3 : enchantment.equals(Enchantment.MENDING) ? 2 : enchantment.getMaxLevel();
    }

    /** If a copied book gave a level the table can't give by itself. */
    boolean copiedTopLevel() {
        return copies.stream().anyMatch(copy -> enchantments.get(copy.enchantment()) > MAX_LEVEL_WITHOUT_BOOK);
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
            if (!DungeonsAndTaverns.owns(e) && (stack.getType() == Material.BOOK || items.contains(type)) && !(gilded && e.equals(Enchantment.UNBREAKING))) {
                pool.add(e);
            }
        }
        return pool;
    }

    /** Adds the chiseled bookshelves that reach the table to the list, and returns the number of other bookshelves. */
    static int findShelves(Block table, List<Block> chiseled) {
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
        return bookshelves;
    }

    /** The same seed and surroundings always give the same offer, so the preview matches the result. */
    static Offer roll(Block table, ItemStack stack, Random random, boolean effect) {
        List<Block> chiseled = new ArrayList<>();
        int bookshelves = findShelves(table, chiseled);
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
        if (picked.containsKey(Enchantment.MENDING) && Slots.overcharged(stack, picked)) {
            replaceMending(stack, random, picked, copies);
        }
        if (book && Items.id(stack).isEmpty()) {
            picked.replaceAll((e, l) -> Math.ceilDiv(l, 2)); // plain books get half the level
        }
        Map<Enchantment, Integer> given = new LinkedHashMap<>(picked);
        if (effect) { // one more level for free, but V still needs a book
            given.replaceAll((e, l) -> Math.min(l + 1, Math.min(Math.max(l, MAX_LEVEL_WITHOUT_BOOK), e.getMaxLevel())));
            if (given.containsKey(Enchantment.MENDING) && Slots.overcharged(stack, given)) {
                replaceMending(stack, random, given, copies);
            }
        }
        return new Offer(picked, given, copies);
    }

    /** Mending does nothing on Overcharged gear, so another enchantment takes its place. */
    static void replaceMending(ItemStack stack, Random random, Map<Enchantment, Integer> picked, List<Copy> copies) {
        int level = picked.remove(Enchantment.MENDING);
        copies.removeIf(copy -> copy.enchantment().equals(Enchantment.MENDING));
        List<Enchantment> others = pool(stack).stream().filter(e -> !e.equals(Enchantment.MENDING) && !e.isCursed()
                && picked.keySet().stream().allMatch(p -> !p.equals(e) && !p.conflictsWith(e))).toList();
        if (!others.isEmpty()) {
            Enchantment other = weighted(others, random);
            picked.put(other, Math.min(level, other.getMaxLevel()));
        }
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
        if (Items.isEmpty(source) || !(source.getItemMeta() instanceof EnchantmentStorageMeta meta) || Items.isTableBook(source)) {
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
        ItemStack result = stack.getType() == Material.BOOK ? new ItemStack(Material.ENCHANTED_BOOK) : stack.clone();
        Items.setEnchantments(result, given);
        if (stack.getType() == Material.BOOK && Items.id(stack).isEmpty()) {
            Items.markTableBook(result);
        }
        Items.mark(result, Items.TABLE_LEVELS, price());
        Slots.show(result);
        return result;
    }

    /** Each copied book has a chance to lose a level of the copied enchantment (always with Dungeons and Taverns), and disappears with its last one. Returns if one did. */
    boolean wearBooks(Random random) {
        boolean wornOut = false;
        for (Copy copy : copies) {
            if (!DungeonsAndTaverns.owns(copy.enchantment()) && random.nextInt(100) >= WEAR_CHANCE || !(copy.shelf().getState(false) instanceof ChiseledBookshelf shelf)) {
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
            wornOut |= !meta.hasStoredEnchants();
        }
        return wornOut;
    }
}
