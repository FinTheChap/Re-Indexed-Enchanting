package com.astrazoey.indexed;

import com.astrazoey.indexed.registry.IndexedItems;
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
import java.util.Map;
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

    public static boolean isMending(Enchantment enchantment) {
        return enchantment == Enchantments.MENDING;
    }

    public static boolean hasMending(ItemStack stack) {
        return EnchantmentHelper.getEnchantments(stack).keySet().stream().anyMatch(Overcharge::isMending);
    }

    private static int slotValue(Enchantment enchantment, int level) {
        return enchantment.isCurse() ? -level : level;
    }

    /**
     * For enchantments about to be applied to {@code stack} (enchanting table / enchant_with_levels):
     * if the result would be Overcharged, each Mending entry is swapped for another valid enchantment at the
     * same level (keeps the slot count) instead of being dropped. Only if nothing else fits is it removed.
     * Returns the input list unchanged when nothing needs to change.
     */
    public static List<EnchantmentInstance> replaceMendingIfOvercharged(ItemStack stack, List<EnchantmentInstance> picked,
                                                                       Collection<Enchantment> pool, RandomSource random) {
        if (!hasCap(stack) || picked.stream().noneMatch(e -> isMending(e.enchantment))) {
            return picked;
        }
        int total = MaxEnchantingSlots.getCurrent(stack);
        for (EnchantmentInstance e : picked) {
            total += slotValue(e.enchantment, e.level);
        }
        if (total <= MaxEnchantingSlots.getEnchantType(stack).getMaxEnchantingSlots()) {
            return picked;
        }

        List<EnchantmentInstance> result = new ArrayList<>(picked.size());
        for (EnchantmentInstance e : picked) {
            if (!isMending(e.enchantment)) {
                result.add(e);
            }
        }
        for (EnchantmentInstance e : picked) {
            if (isMending(e.enchantment)) {
                Set<Enchantment> present = new HashSet<>(EnchantmentHelper.getEnchantments(stack).keySet());
                result.forEach(r -> present.add(r.enchantment));
                Enchantment replacement = pickReplacement(stack, present, pool, random);
                if (replacement != null) {
                    result.add(new EnchantmentInstance(replacement, Math.min(e.level, replacement.getMaxLevel())));
                }
            }
        }
        return result;
    }

    /**
     * For an already-enchanted stack (loot functions): if it is Overcharged and has Mending,
     * Mending is swapped for another valid enchantment at the same level (or removed if none fits).
     */
    public static void removeMendingIfOvercharged(ItemStack stack, Collection<Enchantment> pool, RandomSource random) {
        if (!isOvercharged(stack) || !hasMending(stack)) {
            return;
        }
        int mendingLevel = 0;
        for (var entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            if (isMending(entry.getKey())) {
                mendingLevel = entry.getValue();
            }
        }
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
        enchantments.keySet().removeIf(Overcharge::isMending);
        Enchantment replacement = pickReplacement(stack, new HashSet<>(enchantments.keySet()), pool, random);
        if (replacement != null) {
            enchantments.put(replacement, Math.min(mendingLevel, replacement.getMaxLevel()));
        }
        Enchants.set(stack, enchantments);
    }

    /** Weighted pick of a non-curse, non-Mending enchantment that supports the item and is compatible with {@code present}. */
    private static Enchantment pickReplacement(ItemStack stack, Set<Enchantment> present,
                                                       Collection<Enchantment> pool, RandomSource random) {
        List<Enchantment> candidates = new ArrayList<>();
        int totalWeight = 0;
        for (Enchantment candidate : pool) {
            if (isMending(candidate) || candidate.isCurse() || present.contains(candidate)
                    || !candidate.canEnchant(stack) || candidate.getRarity().getWeight() <= 0) {
                continue;
            }
            boolean compatible = true;
            for (Enchantment other : present) {
                if (!candidate.isCompatibleWith(other)) {
                    compatible = false;
                    break;
                }
            }
            if (compatible) {
                candidates.add(candidate);
                totalWeight += candidate.getRarity().getWeight();
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        int roll = random.nextInt(totalWeight);
        for (Enchantment candidate : candidates) {
            roll -= candidate.getRarity().getWeight();
            if (roll < 0) {
                return candidate;
            }
        }
        return candidates.get(candidates.size() - 1);
    }
}
