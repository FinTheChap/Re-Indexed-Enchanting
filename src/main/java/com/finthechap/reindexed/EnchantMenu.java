package com.finthechap.reindexed;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * A chest menu that looks like an enchanting table. Every row is a button: invisible copies of the
 * finished item fill it, so its tooltip shows wherever you point.
 */
final class EnchantMenu implements InventoryHolder {
    private static final int ITEM = 18, LAPIS = 19, BUTTON_COLUMN = 3;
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
        MenuText text = new MenuText(Items.isEmpty(lapis));
        ItemStack[] contents = new ItemStack[27];
        contents[ITEM] = item;
        contents[LAPIS] = lapis;
        for (int row = 0; row < 3; row++) {
            Offer offer = offers[row];
            boolean enabled = offer != null && canPay(offer, lapis);
            text.button(row, enabled);
            if (offer == null) {
                continue;
            }
            int max = Slots.max(item), used = Slots.used(offer.given());
            MenuText.Orb orb = max == 0 || used * 2 <= max ? MenuText.Orb.SMALL : used <= max ? MenuText.Orb.LARGE : MenuText.Orb.OVERCHARGED;
            text.offer(row, enabled, orb, names(offer), offer.requiredLevels());
            ItemStack preview = preview(item, lapis, offer);
            for (int column = BUTTON_COLUMN; column < 9; column++) {
                contents[row * 9 + column] = preview;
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

    /** The finished item without its picture, with Minecraft's own price lines below. */
    private ItemStack preview(ItemStack item, ItemStack lapis, Offer offer) {
        ItemStack preview = offer.result(item);
        preview.editMeta(meta -> {
            List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
            lore.add(Component.empty());
            boolean enoughLevels = free() || player.getLevel() >= offer.requiredLevels();
            if (enoughLevels) {
                boolean enoughLapis = free() || !Items.isEmpty(lapis) && lapis.getAmount() >= offer.price();
                lore.add(price("lapis", offer.price(), enoughLapis));
                lore.add(price("level", offer.price(), true));
            } else {
                lore.add(Component.translatable("container.enchant.level.requirement", NamedTextColor.RED, Component.text(offer.requiredLevels())).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            meta.setItemModel(new NamespacedKey("indexed", "blank"));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            if (meta instanceof Damageable damageable) {
                damageable.setDamage(0); // no durability bar on every slot
            }
        });
        return preview;
    }

    private static Component price(String kind, int amount, boolean enough) {
        return Component.translatable("container.enchant." + kind + (amount == 1 ? ".one" : ".many"), enough ? NamedTextColor.GRAY : NamedTextColor.RED, Component.text(amount))
                .decoration(TextDecoration.ITALIC, false);
    }

    private void redraw() {
        draw(inventory.getItem(ITEM), inventory.getItem(LAPIS));
    }

    private void roll(ItemStack item) {
        for (int i = 0; i < 3; i++) {
            offers[i] = Offer.canEnchant(item) ? Offer.roll(table, item, new Random(player.getEnchantmentSeed() * 31L + i), Globe.hasEffect(player)) : null;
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
        ItemStack result = shown.result(item);
        inventory.setItem(ITEM, result);
        boolean wornOut = !free() && shown.wearBooks(ThreadLocalRandom.current());
        player.incrementStatistic(Statistic.ITEM_ENCHANTED);
        awardAdvancements(item, result, shown, wornOut);
        player.setEnchantmentSeed(ThreadLocalRandom.current().nextInt());
        player.getWorld().playSound(table.getLocation().toCenterLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1, 1);
        return true;
    }

    private void awardAdvancements(ItemStack item, ItemStack result, Offer offer, boolean wornOut) {
        Advancements.award(player, NamespacedKey.minecraft("story/enchant_item"));
        if (Items.id(item).equals(Items.GILDED_BOOK)) {
            Advancements.award(player, "enchant_gold_book");
        }
        if (Globe.hasEffect(player)) {
            Advancements.award(player, "enchanted");
        }
        if (Slots.overcharged(result)) {
            Advancements.award(player, "overcharge_item");
        }
        if (!offer.copies().isEmpty()) {
            Advancements.award(player, "copy_shelf_book");
        }
        if (offer.copiedTopLevel()) {
            Advancements.award(player, "copy_level_five");
        }
        if (wornOut) {
            Advancements.award(player, "wear_out_book");
        }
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

    /** For the enchanting table's letters, which are only a to z. */
    private static String names(Offer offer) {
        return offer.given().keySet().stream().map(e -> e.getKey().getKey().replaceAll("[^a-z]", " ").strip()).collect(Collectors.joining(" "));
    }
}
