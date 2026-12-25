package com.finthechap.reindexed;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;

/** Gives the advancements that a datapack can't detect by itself. */
final class Advancements implements Listener {
    /** Ours, without the "story/". Does nothing if advancements are switched off. */
    static void award(Player player, String name) {
        award(player, new NamespacedKey("indexed", "story/" + name));
    }

    static void award(Player player, NamespacedKey key) {
        Advancement advancement = Bukkit.getAdvancement(key);
        if (advancement != null) {
            var progress = player.getAdvancementProgress(advancement);
            progress.getRemainingCriteria().forEach(progress::awardCriteria);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK || !(event.getDamager() instanceof Player player)) {
            return;
        }
        ItemStack weapon = player.getInventory().getItemInMainHand();
        int max = Slots.max(weapon);
        if (weapon.getType() == Material.GOLDEN_SWORD && max > 0 && Slots.used(Items.enchantments(weapon)) >= max) {
            award(player, "max_gold");
        }
        if (weapon.getEnchantmentLevel(Enchantment.KNOCKBACK) >= 5) {
            award(player, "max_knockback");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        ItemStack bow = event.getBow();
        if (event.getEntity() instanceof Player player && bow != null && bow.getType() == Material.CROSSBOW && bow.getEnchantmentLevel(Enchantment.MULTISHOT) >= 5) {
            award(player, "multishot_crossbow");
        }
    }

    /** A click on the result doesn't always take it, so check a tick later if Vitalis was used up. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAnvil(InventoryClickEvent event) {
        if (event.getRawSlot() != 2 || !(event.getView().getTopInventory() instanceof AnvilInventory anvil) || !(event.getWhoClicked() instanceof Player player)
                || !Items.id(anvil.getSecondItem()).equals(Items.VITALIS)) {
            return;
        }
        int before = anvil.getSecondItem().getAmount();
        Bukkit.getScheduler().runTask(ReIndexed.get(), () -> {
            ItemStack left = anvil.getSecondItem();
            if (player.getOpenInventory().getTopInventory().equals(anvil) && (Items.isEmpty(left) || left.getAmount() < before)) {
                award(player, "repair_item");
            }
        });
    }
}
