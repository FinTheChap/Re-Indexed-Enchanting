package com.finthechap.reindexed;

import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Enchantment slots: each level uses one, a curse gives one back. Gear with too many is Overcharged. */
final class Slots {
    /** Marks our lines in an item's description, so they can be found and replaced. */
    private static final String MARK = "indexed:slots";

    private Slots() {
    }

    /** The config key for an item: its own name, or else its material, such as "diamond". Null without a limit. */
    private static String key(ItemStack stack) {
        FileConfiguration config = ReIndexed.get().getConfig();
        if (Items.isEmpty(stack) || !stack.hasData(DataComponentTypes.MAX_DAMAGE) || !config.getBoolean("slots.enabled")) {
            return null;
        }
        String name = stack.getType().getKey().getKey();
        for (String key : List.of("slots.items." + name, "slots.items." + name.split("_")[0])) {
            if (config.getInt(key + ".slots") > 0) {
                return key;
            }
        }
        return null;
    }

    /** 0 for items without a limit. */
    static int max(ItemStack stack) {
        String key = key(stack);
        return key == null ? 0 : ReIndexed.get().getConfig().getInt(key + ".slots");
    }

    static int used(Map<Enchantment, Integer> enchantments) {
        return enchantments.entrySet().stream().mapToInt(e -> e.getKey().isCursed() ? -e.getValue() : e.getValue()).sum();
    }

    static boolean overcharged(ItemStack stack, Map<Enchantment, Integer> enchantments) {
        int max = max(stack);
        return max > 0 && used(enchantments) > max;
    }

    static boolean overcharged(ItemStack stack) {
        return overcharged(stack, Items.enchantments(stack));
    }

    /** Vitalis for a full repair: more for expensive materials and fuller slots. */
    static int vitalisNeeded(ItemStack stack) {
        String key = key(stack);
        if (key == null) {
            return 4;
        }
        return vitalisNeeded(used(Items.enchantments(stack)), max(stack), Enchantments.forgeryLevel(stack), ReIndexed.get().getConfig().getDouble(key + ".vitalis"));
    }

    static int vitalisNeeded(int used, int max, int forgery, double scaling) {
        return 1 + Math.max(0, (int) ((Math.round(6f * used / max) - 3 * forgery) * (float) scaling));
    }

    /** Writes the "8/12" line on gear, or removes it when it's switched off. Returns whether the item changed. */
    static boolean show(ItemStack stack) {
        if (Items.isEmpty(stack) || !stack.hasData(DataComponentTypes.MAX_DAMAGE)) {
            return false;
        }
        List<Component> old = stack.lore() == null ? List.of() : stack.lore();
        List<Component> lore = new ArrayList<>(old);
        lore.removeIf(line -> MARK.equals(line.insertion()));
        int max = max(stack);
        if (max > 0 && ReIndexed.get().getConfig().getBoolean("slots.show-on-items")) {
            int used = used(Items.enchantments(stack));
            lore.add(line(used + "/" + max, used > max ? NamedTextColor.RED : NamedTextColor.BLUE));
            if (used > max && stack.containsEnchantment(Enchantment.MENDING)) {
                lore.add(line("Mending inactive (Overcharged)", NamedTextColor.DARK_GRAY));
            }
        }
        if (lore.equals(old)) {
            return false;
        }
        stack.lore(lore.isEmpty() ? null : lore);
        return true;
    }

    private static Component line(String text, NamedTextColor color) {
        return Items.line(text, color).insertion(MARK);
    }
}
