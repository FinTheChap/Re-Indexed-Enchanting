package com.astrazoey.indexed;

import com.astrazoey.indexed.registry.IndexedItems;
import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Overcharged = gear with more enchantment levels than its cap (curses count negative).
 * Overcharged gear is unrepairable special loot, so it must never carry a working Mending.
 */
public final class Overcharge {

    private Overcharge() {
    }

    /** Gear with an enchanting cap. Books never have one. */
    public static boolean hasCap(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK) || stack.is(IndexedItems.GOLD_BOUND_BOOK)) {
            return false;
        }
        return MaxEnchantingSlots.getEnchantType(stack) != null;
    }

    public static boolean isOvercharged(ItemStack stack) {
        return hasCap(stack) && MaxEnchantingSlots.getCurrent(stack) > MaxEnchantingSlots.getEnchantType(stack).getMaxEnchantingSlots();
    }

    public static boolean isMending(Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.MENDING);
    }

    public static boolean hasMending(ItemStack stack) {
        return stack.getEnchantments().keySet().stream().anyMatch(Overcharge::isMending);
    }

    private static int slotValue(Holder<Enchantment> enchantment, int level) {
        return enchantment.is(EnchantmentTags.CURSE) ? -level : level;
    }

    /**
     * For enchantments about to be applied to {@code stack} (enchanting table / enchant_with_levels):
     * if the result would be Overcharged, each Mending entry is swapped for another valid enchantment at the
     * same level (keeps the slot count) instead of being dropped. Only if nothing else fits is it removed.
     * Returns the input list unchanged when nothing needs to change.
     */
    public static List<EnchantmentInstance> replaceMendingIfOvercharged(ItemStack stack, List<EnchantmentInstance> picked,
                                                                       Collection<Holder<Enchantment>> pool, RandomSource random) {
        if (!hasCap(stack) || picked.stream().noneMatch(e -> isMending(e.enchantment()))) {
            return picked;
        }
        int total = MaxEnchantingSlots.getCurrent(stack);
        for (EnchantmentInstance e : picked) {
            total += slotValue(e.enchantment(), e.level());
        }
        if (total <= MaxEnchantingSlots.getEnchantType(stack).getMaxEnchantingSlots()) {
            return picked;
        }

        List<EnchantmentInstance> result = new ArrayList<>(picked.size());
        for (EnchantmentInstance e : picked) {
            if (!isMending(e.enchantment())) {
                result.add(e);
            }
        }
        for (EnchantmentInstance e : picked) {
            if (isMending(e.enchantment())) {
                Set<Holder<Enchantment>> present = new HashSet<>(stack.getEnchantments().keySet());
                result.forEach(r -> present.add(r.enchantment()));
                Holder<Enchantment> replacement = pickReplacement(stack, present, pool, random);
                if (replacement != null) {
                    result.add(new EnchantmentInstance(replacement, Math.min(e.level(), replacement.value().getMaxLevel())));
                }
            }
        }
        return result;
    }

    /**
     * For an already-enchanted stack (loot functions): if it is Overcharged and has Mending,
     * Mending is swapped for another valid enchantment at the same level (or removed if none fits).
     */
    public static void removeMendingIfOvercharged(ItemStack stack, Collection<Holder<Enchantment>> pool, RandomSource random) {
        if (!isOvercharged(stack) || !hasMending(stack)) {
            return;
        }
        int mendingLevel = 0;
        for (var entry : stack.getEnchantments().entrySet()) {
            if (isMending(entry.getKey())) {
                mendingLevel = entry.getIntValue();
            }
        }
        EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.removeIf(Overcharge::isMending));
        Holder<Enchantment> replacement = pickReplacement(stack, new HashSet<>(stack.getEnchantments().keySet()), pool, random);
        if (replacement != null) {
            int level = Math.min(mendingLevel, replacement.value().getMaxLevel());
            EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(replacement, level));
        }
    }

    /** Weighted pick of a non-curse, non-Mending enchantment that supports the item and is compatible with {@code present}. */
    private static Holder<Enchantment> pickReplacement(ItemStack stack, Set<Holder<Enchantment>> present,
                                                       Collection<Holder<Enchantment>> pool, RandomSource random) {
        List<Holder<Enchantment>> candidates = new ArrayList<>();
        int totalWeight = 0;
        for (Holder<Enchantment> candidate : pool) {
            if (isMending(candidate) || candidate.is(EnchantmentTags.CURSE) || present.contains(candidate)
                    || !candidate.value().isSupportedItem(stack) || candidate.value().getWeight() <= 0) {
                continue;
            }
            boolean compatible = true;
            for (Holder<Enchantment> other : present) {
                if (!Enchantment.areCompatible(candidate, other)) {
                    compatible = false;
                    break;
                }
            }
            if (compatible) {
                candidates.add(candidate);
                totalWeight += candidate.value().getWeight();
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        int roll = random.nextInt(totalWeight);
        for (Holder<Enchantment> candidate : candidates) {
            roll -= candidate.value().getWeight();
            if (roll < 0) {
                return candidate;
            }
        }
        return candidates.getLast();
    }
}
