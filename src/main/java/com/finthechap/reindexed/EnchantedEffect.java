package com.finthechap.reindexed;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Enchanted effect from a full Crystal Globe: the enchanting table gives an extra level for free.
 * A server can't add an effect icon to the normal game, so a bar at the top of the screen counts down. Runs every second.
 */
final class EnchantedEffect implements Listener, Runnable {
    /** Seconds left. Only counts down while the player is online. */
    private static final NamespacedKey SECONDS = new NamespacedKey("indexed", "enchanted_seconds");
    private final Map<UUID, BossBar> bars = new HashMap<>();

    static void give(Player player, int seconds) {
        player.getPersistentDataContainer().set(SECONDS, PersistentDataType.INTEGER, seconds);
    }

    static boolean has(Player player) {
        return secondsLeft(player) > 0;
    }

    private static int secondsLeft(Player player) {
        return player.getPersistentDataContainer().getOrDefault(SECONDS, PersistentDataType.INTEGER, 0);
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Globe.ambience(player);
            int seconds = secondsLeft(player);
            if (seconds <= 0) {
                clear(player);
                continue;
            }
            BossBar bar = bars.computeIfAbsent(player.getUniqueId(), id -> BossBar.bossBar(Component.empty(), 1, BossBar.Color.PURPLE, BossBar.Overlay.PROGRESS));
            bar.name(Component.text("Enchanted " + seconds / 60 + ":" + "%02d".formatted(seconds % 60)));
            bar.progress(Math.min(1, seconds / (float) Math.max(1, Globe.effectSeconds())));
            player.showBossBar(bar);
            give(player, seconds - 1);
        }
    }

    private void clear(Player player) {
        player.getPersistentDataContainer().remove(SECONDS);
        BossBar bar = bars.remove(player.getUniqueId());
        if (bar != null) {
            player.hideBossBar(bar);
        }
    }

    void hideAll() {
        bars.forEach((id, bar) -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                player.hideBossBar(bar);
            }
        });
        bars.clear();
    }

    // It ends like any other effect

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        clear(event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent event) {
        if (event.getItem().getType() == Material.MILK_BUCKET) {
            clear(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        bars.remove(event.getPlayer().getUniqueId());
    }
}
