package com.astrazoey.indexed;

import com.astrazoey.indexed.registry.IndexedDataComponents;
import com.astrazoey.indexed.registry.IndexedEnchantmentComponents;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.astrazoey.indexed.registry.IndexedItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * One enchanting table button. Starts with a single level I enchantment that bookshelves can raise; bookshelves can also
 * copy enchantments from enchanted books in chiseled bookshelves.
 *
 * @param enchantments what the item gets, before the Enchanted effect's boost
 * @param copies       the books those enchantments were copied from
 */
public record EnchantingTableOffer(List<EnchantmentInstance> enchantments, List<Copy> copies) {

    public static final EnchantingTableOffer NONE = new EnchantingTableOffer(List.of(), List.of());

    private static final int MAX_BOOKSHELVES = 15;
    /** Without a higher level book in a chiseled bookshelf; also limits the Enchanted effect. */
    public static final int MAX_LEVEL_WITHOUT_BOOK = 4;

    public record Copy(BlockPos shelf, int slot, Holder<Enchantment> enchantment, int level) {
    }

    /** EnchantmentInstance has no equals in 1.21.1. */
    public boolean matches(EnchantingTableOffer other) {
        if (!this.copies.equals(other.copies) || this.enchantments.size() != other.enchantments.size()) {
            return false;
        }
        for (int i = 0; i < this.enchantments.size(); i++) {
            EnchantmentInstance a = this.enchantments.get(i);
            EnchantmentInstance b = other.enchantments.get(i);
            if (!a.enchantment.equals(b.enchantment) || a.level != b.level) {
                return false;
            }
        }
        return true;
    }

    /** Highest level the enchanting table (or a Gilded Book) can give. */
    public static int maxLevel(Holder<Enchantment> enchantment) {
        if (enchantment.value().effects().has(IndexedEnchantmentComponents.REDUCE_REPAIR_COST)) {
            return 1; // Forgery
        } else if (enchantment.is(Enchantments.UNBREAKING)) {
            return 3;
        } else if (enchantment.is(Enchantments.MENDING)) {
            return 2;
        }
        return enchantment.value().getMaxLevel();
    }

    /** Levels needed to use the button. */
    public int requiredLevels() {
        return requiredLevels(enchantments);
    }

    public static int requiredLevels(List<EnchantmentInstance> enchantments) {
        int total = 0;
        for (EnchantmentInstance e : enchantments) {
            total += EnchantCosts.cost(e.enchantment, e.level);
        }
        return enchantments.isEmpty() ? 0 : Math.max(1, total);
    }

    /** Deterministic for a given random seed and surroundings, so the preview matches the result. */
    public static EnchantingTableOffer roll(Level level, BlockPos table, ItemStack stack, RandomSource random) {
        List<BlockPos> chiseled = new ArrayList<>();
        int bookshelves = 0;
        MechanicSettings settings = MechanicSettings.get();
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (EnchantingTableBlock.isValidBookShelf(level, table, offset)) {
                bookshelves++;
            } else if (isChiseledShelf(level, table, offset)) {
                chiseled.add(table.offset(offset));
            }
        }
        int shelves = bookshelves + chiseled.size();
        bookshelves = Math.min(bookshelves, MAX_BOOKSHELVES);

        List<Holder<Enchantment>> pool = pool(level, stack);
        Holder<Enchantment> first = WeightedRandom.getRandomItem(random, pool.stream().map(e -> WeightedEntry.wrap(e, e.value().getWeight())).toList()).map(WeightedEntry.Wrapper::data).orElse(null);
        if (first == null) {
            return NONE;
        }
        int firstLevel = 1;
        for (int i = 0; i < bookshelves; i++) {
            if (random.nextInt(100) < settings.bookshelf_level_chance) {
                firstLevel++;
            }
        }
        List<EnchantmentInstance> picked = new ArrayList<>();
        picked.add(new EnchantmentInstance(first, Math.min(Math.min(firstLevel, maxLevelWithoutBook(settings)), maxLevel(first))));

        List<Copy> copies = new ArrayList<>();
        // Shelf books are only copied to gear, so books can't be duplicated
        boolean book = stack.is(Items.BOOK) || stack.is(IndexedItems.GOLD_BOUND_BOOK);
        for (int i = 0; i < bookshelves && !book && settings.shelf_copies; i++) {
            // Each bookshelf looks at one random shelf in range, normal or chiseled
            int spot = random.nextInt(shelves);
            if (spot < chiseled.size()) {
                copyFrom(level, chiseled.get(spot), random.nextInt(ChiseledBookShelfBlockEntity.MAX_BOOKS_IN_STORAGE), stack, random, picked, copies);
            }
        }

        List<EnchantmentInstance> result = Overcharge.replaceMendingIfOvercharged(stack, picked, pool, random);
        copies.removeIf(copy -> result.stream().noneMatch(e -> e.enchantment.equals(copy.enchantment())));
        if (stack.is(Items.BOOK) && settings.weak_table_books) {
            result.replaceAll(e -> new EnchantmentInstance(e.enchantment, halved(e.level)));
        }
        return new EnchantingTableOffer(result, copies);
    }

    private static int maxLevelWithoutBook(MechanicSettings settings) {
        return settings.new_enchanting_table && settings.level_five_needs_book ? MAX_LEVEL_WITHOUT_BOOK : Integer.MAX_VALUE;
    }

    /** Plain books get half the level, rounded up. */
    static int halved(int level) {
        return Math.ceilDiv(level, 2);
    }

    public static boolean isChiseledShelf(Level level, BlockPos table, BlockPos offset) {
        return level.getBlockState(table.offset(offset)).is(Blocks.CHISELED_BOOKSHELF)
                && level.getBlockState(table.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2)).is(BlockTags.ENCHANTMENT_POWER_TRANSMITTER);
    }

    private static List<Holder<Enchantment>> pool(Level level, ItemStack stack) {
        boolean gilded = stack.is(IndexedItems.GOLD_BOUND_BOOK);
        boolean book = gilded || stack.is(Items.BOOK);
        List<Holder<Enchantment>> pool = new ArrayList<>();
        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE).ifPresent(tag -> tag.forEach(e -> {
            if (!IndexedEnchantmentTags.isShelfOnly(e) && (book || e.value().isPrimaryItem(stack)) && !(gilded && e.is(Enchantments.UNBREAKING))) {
                pool.add(e);
            }
        }));
        return pool;
    }

    private static void copyFrom(Level level, BlockPos shelf, int slot, ItemStack stack, RandomSource random, List<EnchantmentInstance> picked, List<Copy> copies) {
        if (!(level.getBlockEntity(shelf) instanceof ChiseledBookShelfBlockEntity blockEntity)) {
            return;
        }
        ItemStack source = blockEntity.getItem(slot);
        if (!source.is(Items.ENCHANTED_BOOK) || source.has(IndexedDataComponents.TABLE_BOOK)) {
            return;
        }
        List<EnchantmentInstance> valid = new ArrayList<>();
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(source).entrySet()) {
            if (isValidCopy(entry.getKey(), stack, picked)) {
                valid.add(new EnchantmentInstance(entry.getKey(), Math.min(entry.getIntValue(), maxLevel(entry.getKey()))));
            }
        }
        if (valid.isEmpty()) {
            return;
        }
        EnchantmentInstance copied = valid.get(random.nextInt(valid.size()));
        EnchantmentInstance existing = picked.stream().filter(e -> e.enchantment.equals(copied.enchantment)).findFirst().orElse(null);
        if (existing != null) {
            if (existing.level >= copied.level) {
                return;
            }
            picked.remove(existing);
            copies.removeIf(copy -> copy.enchantment().equals(copied.enchantment));
        }
        picked.add(copied);
        copies.add(new Copy(shelf, slot, copied.enchantment, copied.level));
    }

    private static boolean isValidCopy(Holder<Enchantment> enchantment, ItemStack stack, List<EnchantmentInstance> picked) {
        return enchantment.value().canEnchant(stack) && picked.stream().allMatch(e -> e.enchantment.equals(enchantment) || Enchantment.areCompatible(e.enchantment, enchantment));
    }

    /** The Enchanted effect adds its level to every enchantment, for free. Only copied level V enchantments are above IV. */
    public static List<EnchantmentInstance> boost(RegistryAccess registries, ItemStack stack, List<EnchantmentInstance> enchantments, int boost, RandomSource random) {
        if (boost <= 0 || enchantments.isEmpty()) {
            return enchantments;
        }
        List<EnchantmentInstance> boosted = new ArrayList<>(enchantments.size());
        for (EnchantmentInstance e : enchantments) {
            int limit = Math.min(Math.max(e.level, maxLevelWithoutBook(MechanicSettings.get())), e.enchantment.value().getMaxLevel());
            boosted.add(new EnchantmentInstance(e.enchantment, Math.min(e.level + boost, limit)));
        }
        // The boost can push gear over its cap: Overcharged gear never gets Mending
        List<Holder<Enchantment>> pool = registries.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE)
                .map(set -> set.stream().filter(e -> !IndexedEnchantmentTags.isShelfOnly(e)).toList()).orElse(List.of());
        return Overcharge.replaceMendingIfOvercharged(stack, boosted, pool, random);
    }

    /** The item a button gives, for the preview. */
    public static ItemStack result(ItemStack stack, List<EnchantmentInstance> enchantments) {
        boolean plain = stack.is(Items.BOOK);
        ItemStack result = plain || stack.is(IndexedItems.GOLD_BOUND_BOOK) ? stack.transmuteCopy(Items.ENCHANTED_BOOK) : stack.copy();
        if (plain && MechanicSettings.get().weak_table_books) {
            result.set(IndexedDataComponents.TABLE_BOOK, Unit.INSTANCE);
        }
        enchantments.forEach(e -> result.enchant(e.enchantment, e.level));
        return result;
    }

    public static int wearChance(MechanicSettings settings, Holder<Enchantment> enchantment) {
        return IndexedEnchantmentTags.isShelfOnly(enchantment) ? settings.dnt_book_wear_chance : settings.book_wear_chance;
    }

    /** Each copied book has a chance to lose a level of the copied enchantment, and disappears with its last one. With D&T enchantments the chance is higher.
     *
     * @return whether a book disappeared
     */
    public boolean wearBooks(Level level, RandomSource random) {
        boolean wornOut = false;
        for (Copy copy : copies) {
            if (random.nextInt(100) < wearChance(MechanicSettings.get(), copy.enchantment()) && level.getBlockEntity(copy.shelf()) instanceof ChiseledBookShelfBlockEntity shelf) {
                ItemStack book = shelf.getItem(copy.slot()).copy();
                EnchantmentHelper.updateEnchantments(book, m -> m.set(copy.enchantment(), m.getLevel(copy.enchantment()) - 1));
                boolean empty = EnchantmentHelper.getEnchantmentsForCrafting(book).isEmpty();
                shelf.setItem(copy.slot(), empty ? ItemStack.EMPTY : book);
                wornOut |= empty;
            }
        }
        return wornOut;
    }
}
