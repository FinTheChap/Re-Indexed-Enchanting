package com.finthechap.reindexed;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * The Crystal Globe block: an invisible barrier with our model shown inside it.
 * shortcut: only the look, it doesn't use up enchantments or give XP; port CrystalGlobeBlock when the plugin becomes real.
 */
final class Globe {
    private static final NamespacedKey STAGE = new NamespacedKey("indexed", "globe_stage");
    private static final int FULL = 8;

    private Globe() {
    }

    static ItemDisplay at(Block block) {
        return block.getType() != Material.BARRIER ? null : block.getWorld().getNearbyEntitiesByType(ItemDisplay.class, block.getLocation().toCenterLocation(), 0.1).stream()
                .filter(d -> d.getPersistentDataContainer().has(STAGE)).findFirst().orElse(null);
    }

    static void place(Block block) {
        block.setType(Material.BARRIER);
        block.getWorld().spawn(block.getLocation().toCenterLocation(), ItemDisplay.class, display -> setStage(display, 0));
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 1, 1);
    }

    private static void setStage(ItemDisplay display, int stage) {
        ItemStack model = Items.crystalGlobe();
        model.editMeta(meta -> meta.setItemModel(new NamespacedKey("indexed", "crystal_globe_" + stage)));
        display.setItemStack(model);
        display.getPersistentDataContainer().set(STAGE, PersistentDataType.INTEGER, stage);
    }

    static void use(Block block, ItemDisplay display, ItemStack held) {
        int stage = display.getPersistentDataContainer().getOrDefault(STAGE, PersistentDataType.INTEGER, 0);
        boolean enchanted = !Items.isEmpty(held) && (held.getItemMeta().hasEnchants() || held.getType() == Material.ENCHANTED_BOOK);
        if (stage < FULL && enchanted) {
            setStage(display, stage + 1);
            block.getWorld().playSound(block.getLocation(), "indexed:use_crystal_globe", 1, 1);
        } else if (stage == FULL && Items.isEmpty(held)) {
            setStage(display, 0);
            block.getWorld().playSound(block.getLocation(), "indexed:harvest_crystal_globe", 1, 1);
            block.getWorld().spawnParticle(Particle.ENCHANT, block.getLocation().toCenterLocation(), 60, 0.4, 0.4, 0.4);
        }
    }

    static void breakIt(Block block, ItemDisplay display, Player player) {
        display.remove();
        block.setType(Material.AIR);
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1, 1);
        if (player.getGameMode() != GameMode.CREATIVE) {
            block.getWorld().dropItemNaturally(block.getLocation().toCenterLocation(), Items.crystalGlobe());
        }
    }
}
