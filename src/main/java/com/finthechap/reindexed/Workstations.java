package com.finthechap.reindexed;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.event.block.BlockPreDispenseEvent;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.data.Directional;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExpEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.player.PlayerItemMendEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.GrindstoneInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.view.AnvilView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Anvil, grindstone and repairs, with the same rules as the mod. */
final class Workstations implements Listener {
    /** An anvil result with this cost can't be taken. */
    private static final int NOT_ALLOWED = -1;
    /** XP for the grindstone result that is being taken right now. */
    private int grindstoneXp = -1;

    private static FileConfiguration config() {
        return ReIndexed.get().getConfig();
    }

    // Anvil

    @EventHandler(priority = EventPriority.LOW) // so other plugins can still change our result
    public void onAnvil(PrepareAnvilEvent event) {
        AnvilView view = event.getView();
        ItemStack first = event.getInventory().getFirstItem(), second = event.getInventory().getSecondItem();
        if (Items.isEmpty(first)) {
            return;
        }
        ItemStack result;
        if (Items.isEmpty(second)) { // only a new name, which is free
            result = event.getResult();
            view.setRepairCost(0);
        } else {
            result = combine(first, second, view);
        }
        if (Items.isEmpty(result)) {
            event.setResult(null);
            return;
        }
        Slots.show(result);
        if (Slots.overcharged(result)) {
            List<Component> lore = result.lore() == null ? new ArrayList<>() : new ArrayList<>(result.lore());
            lore.add(Items.line("Overcharged! This can't be taken.", NamedTextColor.RED));
            result.lore(lore);
            view.setRepairCost(NOT_ALLOWED);
        }
        event.setResult(result);
    }

    /** Null if the two items don't work together. */
    private static ItemStack combine(ItemStack first, ItemStack second, AnvilView view) {
        boolean vitalis = Items.id(second).equals(Items.VITALIS);
        if (first.getAmount() != 1 || !Items.id(first).isEmpty() || !Items.id(second).isEmpty() && !vitalis) {
            return null;
        }
        ItemStack result = first.clone();
        boolean damageable = result.hasData(DataComponentTypes.MAX_DAMAGE) && result.hasData(DataComponentTypes.DAMAGE) && !result.hasData(DataComponentTypes.UNBREAKABLE);
        int max = damageable ? result.getData(DataComponentTypes.MAX_DAMAGE) : 0, damage = damageable ? result.getData(DataComponentTypes.DAMAGE) : 0;
        int materials = 0;
        if (vitalis || config().getBoolean("anvil.material-repairs") && first.isRepairableBy(second)) {
            if (damage == 0) {
                return null;
            }
            int step = Math.ceilDiv(max, vitalis ? Slots.vitalisNeeded(first) : 1);
            while (damage > 0 && materials < second.getAmount()) {
                damage -= step;
                materials++;
            }
            result.setData(DataComponentTypes.DAMAGE, Math.max(0, damage));
        } else {
            boolean book = second.getType() == Material.ENCHANTED_BOOK;
            if (!book && (first.getType() != second.getType() || !damageable)) {
                return null;
            }
            boolean changed = addEnchantments(result, second, view.getPlayer());
            if (!book && damage > 0) {
                int left = max - second.getData(DataComponentTypes.DAMAGE) + max * 12 / 100;
                result.setData(DataComponentTypes.DAMAGE, Math.max(0, damage - left));
                changed = true;
            }
            if (!changed) {
                return null;
            }
            if (Items.isMarked(first, Items.TABLE_LEVELS) || Items.isMarked(second, Items.TABLE_LEVELS)) {
                Items.mark(result, Items.TABLE_LEVELS, tableLevels(first) + tableLevels(second));
            }
        }
        rename(result, view.getRenameText());
        int total = Offer.total(Items.enchantments(result)), limit = config().getInt("anvil.max-cost");
        int cost = config().getBoolean("anvil.new-costs") ? materials > 0 ? Math.ceilDiv(total, 2) : total : view.getRepairCost();
        view.setRepairCost(vitalis ? 0 : cost(cost, Math.min(limit, 39), Enchantments.forgeryLevel(first), config().getInt("anvil.forgery-discount")));
        view.setRepairItemCountCost(materials);
        return result;
    }

    static int cost(int cost, int limit, int forgery, int discount) {
        return Math.max(1, Math.min(cost, limit) - forgery * discount);
    }

    /** Levels add up, except with plain books from the enchanting table: there the higher level wins. */
    private static boolean addEnchantments(ItemStack result, ItemStack second, HumanEntity player) {
        boolean tableBook = Items.isTableBook(result) || Items.isTableBook(second), changed = false;
        Map<Enchantment, Integer> enchantments = Items.enchantments(result);
        for (var entry : Items.enchantments(second).entrySet()) {
            Enchantment added = entry.getKey();
            boolean fits = result.getType() == Material.ENCHANTED_BOOK || player.getGameMode() == GameMode.CREATIVE || added.canEnchantItem(result);
            if (!fits || enchantments.keySet().stream().anyMatch(e -> !e.equals(added) && e.conflictsWith(added))) {
                continue;
            }
            int now = enchantments.getOrDefault(added, 0);
            int level = tableBook ? Math.max(now, entry.getValue()) : now + entry.getValue();
            enchantments.put(added, Math.max(now, Math.min(level, added.getMaxLevel())));
            changed = true;
        }
        Items.setEnchantments(result, enchantments);
        if (tableBook && result.getType() == Material.ENCHANTED_BOOK) {
            Items.markTableBook(result);
        }
        return changed;
    }

    private static void rename(ItemStack result, String name) {
        result.editMeta(meta -> {
            if (name == null || name.isBlank()) {
                meta.customName(null);
            } else if (!meta.hasCustomName() || !PlainTextComponentSerializer.plainText().serialize(meta.customName()).equals(name)) {
                meta.customName(Component.text(name));
            }
        });
    }

    /** Levels paid at the enchanting table. Enchantments from elsewhere count for a tenth of their price. */
    private static int tableLevels(ItemStack stack) {
        return Items.isMarked(stack, Items.TABLE_LEVELS) ? Items.marked(stack, Items.TABLE_LEVELS) : Offer.total(Items.enchantments(stack)) / 10;
    }

    /** One iron block repairs one stage. Returns false for anything but a chipped or damaged anvil. */
    static boolean repairAnvil(Block block) {
        Material better = switch (block.getType()) {
            case DAMAGED_ANVIL -> Material.CHIPPED_ANVIL;
            case CHIPPED_ANVIL -> Material.ANVIL;
            default -> null;
        };
        if (better == null || !config().getBoolean("anvil.repair-with-iron-blocks")) {
            return false;
        }
        BlockFace facing = ((Directional) block.getBlockData()).getFacing();
        block.setBlockData(better.createBlockData(data -> ((Directional) data).setFacing(facing)));
        block.getWorld().playSound(block.getLocation().toCenterLocation(), Sound.ENTITY_IRON_GOLEM_REPAIR, 1, 1);
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDispense(BlockPreDispenseEvent event) {
        if (event.getBlock().getType() != Material.DISPENSER || event.getItemStack().getType() != Material.IRON_BLOCK || !config().getBoolean("anvil.repair-with-iron-blocks")) {
            return;
        }
        Block target = event.getBlock().getRelative(((Directional) event.getBlock().getBlockData()).getFacing());
        if (!Tag.ANVIL.isTagged(target.getType())) {
            return;
        }
        event.setCancelled(true); // an undamaged anvil keeps the iron block in the dispenser
        if (repairAnvil(target)) {
            var inventory = ((Container) event.getBlock().getState(false)).getInventory();
            inventory.setItem(event.getSlot(), event.getItemStack().asQuantity(event.getItemStack().getAmount() - 1));
        }
    }

    // Grindstone

    @EventHandler(priority = EventPriority.LOW)
    public void onGrindstone(PrepareGrindstoneEvent event) {
        ItemStack result = event.getResult();
        if (Items.isEmpty(result)) {
            return;
        }
        Items.unmark(result);
        if (config().getBoolean("grindstone.enabled") && result.hasData(DataComponentTypes.MAX_DAMAGE) && result.hasData(DataComponentTypes.DAMAGE)
                && !result.hasData(DataComponentTypes.UNBREAKABLE)
                && total(event.getInventory().getUpperItem()) + total(event.getInventory().getLowerItem()) > 0) {
            int max = result.getData(DataComponentTypes.MAX_DAMAGE);
            int damage = result.getData(DataComponentTypes.DAMAGE) + Math.ceilDiv(max * config().getInt("grindstone.durability-cost"), 100);
            result.setData(DataComponentTypes.DAMAGE, Math.min(damage, max - 1)); // never breaks it
        }
        Slots.show(result);
        event.setResult(result);
    }

    private static int total(ItemStack stack) {
        return Offer.total(Items.enchantments(stack));
    }

    /** The XP event doesn't know the items, so their XP is worked out when the result is clicked, right before it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGrindstoneClick(InventoryClickEvent event) {
        if (event.getView().getTopInventory() instanceof GrindstoneInventory grindstone && event.getRawSlot() == 2) {
            grindstoneXp = xp(grindstone.getUpperItem()) + xp(grindstone.getLowerItem());
        }
    }

    @EventHandler
    public void onGrindstoneXp(BlockExpEvent event) {
        if (event.getBlock().getType() == Material.GRINDSTONE && grindstoneXp >= 0 && config().getBoolean("grindstone.enabled")) {
            event.setExpToDrop(grindstoneXp);
        }
        grindstoneXp = -1;
    }

    private static int xp(ItemStack stack) {
        Integer paid = Items.isMarked(stack, Items.TABLE_LEVELS) ? Items.marked(stack, Items.TABLE_LEVELS) : null;
        return xp(total(stack), paid, config().getInt("grindstone.xp-per-level"), config().getInt("grindstone.xp"), config().getInt("grindstone.table-xp"));
    }

    /** A share of the price. Less for items from the enchanting table, and never more levels than were paid there. */
    static int xp(int total, Integer tableLevels, int perLevel, int share, int tableShare) {
        return tableLevels == null ? total * perLevel * share / 100 : Math.min(total * perLevel * tableShare / 100, tableLevels * perLevel);
    }

    // Slots on items

    /** The XP goes to the player instead. */
    @EventHandler(ignoreCancelled = true)
    public void onMend(PlayerItemMendEvent event) {
        event.setCancelled(Slots.overcharged(event.getItem()));
    }

    @EventHandler
    public void onItemChange(PlayerInventorySlotChangeEvent event) {
        ItemStack changed = event.getNewItemStack().clone();
        if (event.getRawSlot() >= 5 && (Slots.show(changed) || Items.updateHint(changed))) { // 0 to 4 are the crafting grid
            // A tick later: the player isn't told about changes made during this event
            Bukkit.getScheduler().runTask(ReIndexed.get(), () -> refresh(event.getPlayer(), event.getSlot()));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        for (int slot = 0; slot < event.getPlayer().getInventory().getSize(); slot++) {
            refresh(event.getPlayer(), slot);
        }
    }

    private static void refresh(Player player, int slot) {
        PlayerInventory inventory = player.getInventory();
        ItemStack stack = inventory.getItem(slot);
        if (Slots.show(stack) || Items.updateHint(stack)) {
            inventory.setItem(slot, stack);
        }
    }
}
