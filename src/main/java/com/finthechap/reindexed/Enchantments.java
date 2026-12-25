package com.finthechap.reindexed;

import io.papermc.paper.event.player.PlayerStopUsingItemEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.Statistic;
import org.bukkit.Tag;
import org.bukkit.block.BlockState;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.weather.LightningStrikeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/** The parts of the enchantment changes that a datapack can't do. The rest is in the datapacks "balance" and "higher_levels". */
final class Enchantments implements Listener {
    private static final int TRIDENT_CHARGE_TICKS = 10;
    /** The tool of the block that is being broken right now; it may be gone when the items drop. */
    private ItemStack tool;

    private static boolean enabled(String setting) {
        return ReIndexed.get().getConfig().getBoolean("enchantments." + setting);
    }

    static Enchantment forgery() {
        return Registry.ENCHANTMENT.get(new NamespacedKey("indexed", "forgery"));
    }

    static int forgeryLevel(ItemStack stack) {
        return enabled("forgery") ? stack.getEnchantmentLevel(forgery()) : 0;
    }

    // Fortune

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        tool = event.getPlayer().getInventory().getItemInMainHand().clone();
    }

    /** Drops again with our odds. Only the block's own items are replaced, not a torch that was attached to it. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent event) {
        BlockState block = event.getBlockState();
        int fortune = tool == null ? 0 : tool.getEnchantmentLevel(Enchantment.FORTUNE);
        if (fortune < 1 || !enabled("balance")) {
            return;
        }
        boolean ore = tag("ore_drops", Tag.REGISTRY_BLOCKS).isTagged(block.getType());
        if (!ore && !tag("fortune_drops", Tag.REGISTRY_BLOCKS).isTagged(block.getType())) {
            return;
        }
        Random random = ThreadLocalRandom.current();
        ItemStack weaker = tool.clone();
        weaker.removeEnchantment(Enchantment.FORTUNE);
        int times = 1;
        if (ore) {
            times = oreTimes(random, fortune);
        } else {
            int level = scaled(random, fortune);
            if (level > 0) {
                weaker.addUnsafeEnchantment(Enchantment.FORTUNE, level);
            }
        }
        List<ItemStack> drops = new ArrayList<>(block.getDrops(weaker, event.getPlayer()));
        Tag<Material> own = tag("fortune_drops", Tag.REGISTRY_ITEMS);
        for (Item item : List.copyOf(event.getItems())) {
            if (!own.isTagged(item.getItemStack().getType())) {
                continue;
            }
            if (drops.isEmpty()) {
                event.getItems().remove(item);
            } else {
                ItemStack drop = drops.removeFirst();
                item.setItemStack(drop.asQuantity(drop.getAmount() * times));
            }
        }
        for (ItemStack drop : drops) {
            block.getWorld().dropItemNaturally(block.getLocation(), drop.asQuantity(drop.getAmount() * times));
        }
    }

    private static Tag<Material> tag(String name, String registry) {
        return Bukkit.getTag(registry, new NamespacedKey("indexed", name), Material.class);
    }

    /** Each level has a 25% chance to add the normal amount once more. */
    static int oreTimes(Random random, int level) {
        int times = 1;
        for (int i = 0; i < level; i++) {
            if (random.nextInt(4) == 0) {
                times++;
            }
        }
        return times;
    }

    /** Fortune V works like Minecraft's III: 3/5 of the level, rounded up or down at random. */
    static int scaled(Random random, int level) {
        return level * 3 / 5 + (random.nextInt(5) < level * 3 % 5 ? 1 : 0);
    }

    // Flame: burns 2 seconds longer for each level

    @EventHandler(ignoreCancelled = true)
    public void onBurn(EntityCombustByEntityEvent event) {
        if (event.getCombuster() instanceof AbstractArrow arrow && arrow.getWeapon() != null && enabled("higher-levels")) {
            int flame = arrow.getWeapon().getEnchantmentLevel(Enchantment.FLAME);
            event.setDuration(event.getDuration() + Math.max(0, flame - 1) * 2);
        }
    }

    // Channeling: more lightning around the target, and lightning from Riptide

    @EventHandler(ignoreCancelled = true)
    public void onLightning(LightningStrikeEvent event) {
        if (event.getCause() != LightningStrikeEvent.Cause.TRIDENT || !enabled("higher-levels")) {
            return;
        }
        Location target = event.getLightning().getLocation();
        Trident trident = target.getNearbyEntitiesByType(Trident.class, 5).stream()
                .min(Comparator.comparingDouble(t -> t.getLocation().distanceSquared(target))).orElse(null);
        int level = trident == null ? 0 : trident.getItemStack().getEnchantmentLevel(Enchantment.CHANNELING);
        int distance = (int) (level * 1.5F);
        for (int i = 2; i <= (level - 1) * 2; i++) {
            strike(target.clone().add(Loot.between(-distance, distance), 0, Loot.between(-distance, distance)), event.getLightning().getCausingPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onRiptideHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && player.isRiptiding() && event.getEntity() instanceof LivingEntity && enabled("higher-levels")
                && player.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.CHANNELING) > 0 && player.getLocation().getBlock().getLightFromSky() == 15) {
            strike(player.getLocation(), player);
            player.getWorld().playSound(player, Sound.ITEM_TRIDENT_THUNDER, SoundCategory.PLAYERS, 5, 1);
        }
    }

    private static void strike(Location location, Player player) {
        location.getWorld().strikeLightning(location).setCausingPlayer(player);
    }

    // Riptide: away from water and rain, the trident can be thrown

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY || !canThrow(player, event.getItem())
                || event.getClickedBlock() != null && event.useInteractedBlock() != Event.Result.DENY && event.getClickedBlock().getType().isInteractable() && !player.isSneaking()) {
            return;
        }
        player.startUsingItem(event.getHand());
    }

    private static boolean canThrow(Player player, ItemStack stack) {
        return stack != null && stack.getType() == Material.TRIDENT && stack.getEnchantmentLevel(Enchantment.RIPTIDE) > 0
                && !player.isInWaterOrRain() && enabled("higher-levels");
    }

    @EventHandler
    public void onRelease(PlayerStopUsingItemEvent event) {
        Player player = event.getPlayer();
        if (event.getTicksHeldFor() < TRIDENT_CHARGE_TICKS || !canThrow(player, event.getItem())) {
            return;
        }
        EquipmentSlot hand = player.getInventory().getItemInMainHand().equals(event.getItem()) ? EquipmentSlot.HAND : EquipmentSlot.OFF_HAND;
        ItemStack stack = player.getInventory().getItem(hand);
        if (!stack.equals(event.getItem())) {
            return;
        }
        boolean creative = player.getGameMode() == GameMode.CREATIVE;
        ItemStack thrown = creative ? stack.clone() : stack.damage(1, player);
        if (Items.isEmpty(thrown)) {
            player.getInventory().setItem(hand, null); // it broke
            return;
        }
        // Minecraft's strength for Riptide: 1.5, and 0.75 more for each further level
        double speed = 2.5 + 0.25 * (1.5 + 0.75 * (thrown.getEnchantmentLevel(Enchantment.RIPTIDE) - 1));
        ItemStack item = thrown.clone();
        Trident trident = player.launchProjectile(Trident.class, player.getLocation().getDirection().multiply(speed), t -> {
            t.setItemStack(item);
            t.setWeapon(item);
            t.setLoyaltyLevel(Math.min(127, item.getEnchantmentLevel(Enchantment.LOYALTY)));
            t.setGlint(true);
            t.setPickupStatus(creative ? AbstractArrow.PickupStatus.CREATIVE_ONLY : AbstractArrow.PickupStatus.ALLOWED);
        });
        if (trident.isValid()) { // not if another plugin stopped it
            if (!creative) {
                player.getInventory().setItem(hand, null);
            }
            player.incrementStatistic(Statistic.USE_ITEM, Material.TRIDENT);
            player.getWorld().playSound(trident, Sound.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 1, 1);
        }
    }
}
