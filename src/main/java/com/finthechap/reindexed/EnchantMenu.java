package com.finthechap.reindexed;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A chest menu that looks like an enchanting table. Every row is a button: the finished item is in the fourth column,
 * and invisible copies of it fill the rest of the row, so its tooltip shows wherever you point.
 */
final class EnchantMenu implements InventoryHolder {
    private static final int ITEM = 9, LAPIS = 10, BUTTON_COLUMN = 3;
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};
    private final Player player;
    private final Block table;
    private final Offer[] offers = new Offer[3];
    private Inventory inventory;
    private boolean redrawing;

    EnchantMenu(Player player, Block table) {
        this.player = player;
        this.table = table;
        draw(null, null);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** The text is part of the title, which can only be set when a menu opens, so every change opens a new one. */
    private void draw(ItemStack item, ItemStack lapis) {
        roll(item);
        MenuText text = new MenuText();
        ItemStack[] contents = new ItemStack[27];
        contents[ITEM] = item;
        contents[LAPIS] = lapis;
        for (int row = 0; row < 3; row++) {
            Offer offer = offers[row];
            boolean enabled = offer != null && canPay(offer, lapis);
            text.bar(row, enabled);
            if (offer == null) {
                continue;
            }
            var first = offer.enchantments().entrySet().iterator().next();
            int more = offer.enchantments().size() - 1;
            String level = "Level " + offer.requiredLevels();
            text.text(82, row * 2, MenuText.fit(name(first.getKey()) + (first.getKey().getMaxLevel() == 1 ? "" : " " + ROMAN[first.getValue()]), 86), enabled ? 0x3B2A1A : 0x6B6257);
            if (more > 0) {
                text.text(82, row * 2 + 1, "+" + more + " more", enabled ? 0x6B4A9E : 0x7A7286);
            }
            text.text(168 - MenuText.width(level), row * 2 + 1, level, enabled ? 0x2C6E1B : 0x9C2F2F);

            ItemStack shown = offer.result(item);
            shown.editMeta(meta -> {
                List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
                lore.add(Component.empty());
                lore.add(Items.line("Needs level " + offer.requiredLevels(), player.getLevel() >= offer.requiredLevels() || free() ? NamedTextColor.GREEN : NamedTextColor.RED));
                lore.add(Items.line("Costs " + offer.price() + (offer.price() == 1 ? " level" : " levels") + " and " + offer.price() + " lapis lazuli", NamedTextColor.GRAY));
                meta.lore(lore);
            });
            ItemStack invisible = shown.clone();
            invisible.editMeta(meta -> {
                meta.setItemModel(new NamespacedKey("indexed", "blank"));
                if (meta instanceof Damageable damageable) {
                    damageable.setDamage(0); // no durability bar on every slot
                }
            });
            for (int column = BUTTON_COLUMN; column < 9; column++) {
                contents[row * 9 + column] = column == BUTTON_COLUMN ? shown : invisible;
            }
        }

        InventoryView old = player.getOpenInventory();
        ItemStack cursor = inventory == null ? null : old.getCursor();
        if (inventory != null) {
            old.setCursor(null); // or it would drop into the inventory while the menu changes
            inventory.clear();
        }
        inventory = Bukkit.createInventory(this, 27, text.build());
        inventory.setContents(contents);
        redrawing = true;
        InventoryView opened;
        try {
            opened = player.openInventory(inventory);
        } finally {
            redrawing = false;
        }
        if (opened == null) { // another plugin said no
            give(cursor);
            returnItems();
        } else if (!Items.isEmpty(cursor)) {
            opened.setCursor(cursor);
        }
    }

    private void redraw() {
        draw(inventory.getItem(ITEM), inventory.getItem(LAPIS));
    }

    private void roll(ItemStack item) {
        for (int i = 0; i < 3; i++) {
            offers[i] = Offer.canEnchant(item) ? Offer.roll(table, item, new Random(player.getEnchantmentSeed() * 31L + i)) : null;
        }
    }

    private boolean free() {
        return player.getGameMode() == GameMode.CREATIVE;
    }

    private boolean canPay(Offer offer, ItemStack lapis) {
        return free() || player.getLevel() >= offer.requiredLevels() && !Items.isEmpty(lapis) && lapis.getAmount() >= offer.price();
    }

    void click(InventoryClickEvent event) {
        boolean top = event.getClickedInventory() == inventory;
        if (!top && !event.isShiftClick()) {
            event.setCancelled(event.getAction() == InventoryAction.COLLECT_TO_CURSOR); // would collect the previews
            return;
        }
        event.setCancelled(true);
        if (table.getType() != Material.ENCHANTING_TABLE || table.getLocation().distanceSquared(player.getLocation()) > 100) {
            Bukkit.getScheduler().runTask(ReIndexed.get(), () -> player.closeInventory());
            return;
        }
        int slot = event.getSlot();
        ItemStack item = inventory.getItem(ITEM), lapis = inventory.getItem(LAPIS), cursor = event.getCursor();
        boolean changed = false;
        if (!top) {
            changed = moveIn(event.getCurrentItem(), event);
        } else if (event.isShiftClick() && (slot == ITEM || slot == LAPIS)) {
            ItemStack stack = inventory.getItem(slot);
            if (!Items.isEmpty(stack)) {
                inventory.setItem(slot, player.getInventory().addItem(stack).values().stream().findFirst().orElse(null));
                changed = true;
            }
        } else if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) {
            return;
        } else if (slot == ITEM) {
            if (Items.isEmpty(cursor) || Items.isEmpty(item) || cursor.getAmount() == 1) {
                if (Items.isEmpty(cursor)) {
                    inventory.setItem(ITEM, null);
                    event.getView().setCursor(item);
                } else {
                    inventory.setItem(ITEM, cursor.asOne());
                    event.getView().setCursor(Items.isEmpty(item) ? cursor.asQuantity(cursor.getAmount() - 1) : item);
                }
                changed = true;
            }
        } else if (slot == LAPIS) {
            if (Items.isEmpty(cursor)) {
                inventory.setItem(LAPIS, null);
                event.getView().setCursor(lapis);
                changed = true;
            } else if (cursor.isSimilar(new ItemStack(Material.LAPIS_LAZULI))) {
                int moved = addLapis(event.getClick() == ClickType.RIGHT ? 1 : cursor.getAmount());
                event.getView().setCursor(cursor.asQuantity(cursor.getAmount() - moved));
                changed = moved > 0;
            }
        } else if (slot % 9 >= BUTTON_COLUMN) {
            changed = enchant(slot / 9);
        }
        if (changed) {
            Bukkit.getScheduler().runTask(ReIndexed.get(), () -> {
                if (player.getOpenInventory().getTopInventory().getHolder(false) == this) {
                    redraw();
                }
            });
        }
    }

    private boolean moveIn(ItemStack stack, InventoryClickEvent event) {
        if (Items.isEmpty(stack)) {
            return false;
        }
        int moved = 0;
        if (stack.isSimilar(new ItemStack(Material.LAPIS_LAZULI))) {
            moved = addLapis(stack.getAmount());
        } else if (Items.isEmpty(inventory.getItem(ITEM)) && Offer.canEnchant(stack)) {
            inventory.setItem(ITEM, stack.asOne());
            moved = 1;
        }
        if (moved > 0) {
            event.setCurrentItem(stack.asQuantity(stack.getAmount() - moved));
        }
        return moved > 0;
    }

    private int addLapis(int amount) {
        ItemStack lapis = inventory.getItem(LAPIS);
        int now = Items.isEmpty(lapis) ? 0 : lapis.getAmount();
        int moved = Math.min(amount, 64 - now);
        if (moved > 0) {
            inventory.setItem(LAPIS, new ItemStack(Material.LAPIS_LAZULI, now + moved));
        }
        return moved;
    }

    private boolean enchant(int row) {
        ItemStack item = inventory.getItem(ITEM), lapis = inventory.getItem(LAPIS);
        Offer shown = offers[row];
        if (shown == null) {
            return false;
        }
        roll(item);
        if (!shown.equals(offers[row])) {
            return true; // the shelves changed since the menu was drawn: show the new offer first
        }
        if (!canPay(shown, lapis)) {
            return false;
        }
        if (!free()) {
            player.setLevel(player.getLevel() - shown.price());
            inventory.setItem(LAPIS, lapis.asQuantity(lapis.getAmount() - shown.price()));
        }
        inventory.setItem(ITEM, shown.result(item));
        shown.wearBooks(ThreadLocalRandom.current());
        player.setEnchantmentSeed(ThreadLocalRandom.current().nextInt());
        player.getWorld().playSound(table.getLocation().toCenterLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1, 1);
        return true;
    }

    void closed() {
        if (!redrawing) {
            returnItems();
        }
    }

    private void returnItems() {
        ItemStack item = inventory.getItem(ITEM), lapis = inventory.getItem(LAPIS);
        inventory.clear();
        give(item);
        give(lapis);
    }

    private void give(ItemStack stack) {
        if (Items.isEmpty(stack)) {
            return;
        }
        if (player.isDead()) {
            player.getWorld().dropItemNaturally(player.getLocation(), stack);
        } else {
            player.getInventory().addItem(stack).values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        }
    }

    /** The menu's font only has English letters, so names come from the id: bane_of_arthropods is Bane of Arthropods. */
    static String name(Enchantment enchantment) {
        StringBuilder name = new StringBuilder();
        for (String word : enchantment.getKey().getKey().split("_")) {
            name.append(name.isEmpty() ? "" : " ").append(word.equals("of") || word.equals("the") ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1));
        }
        return name.toString();
    }
}
