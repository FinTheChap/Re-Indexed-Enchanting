package com.finthechap.reindexed;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.block.ChiseledBookshelf;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Floating text with the book you look at in a chiseled bookshelf. Only that player sees it. */
final class ShelfText implements Runnable {
    private record Shown(TextDisplay display, Location shelf, int slot, ItemStack book) {
    }

    private final Map<UUID, Shown> shown = new HashMap<>();

    @Override
    public void run() {
        Bukkit.getOnlinePlayers().forEach(this::update);
    }

    private void update(Player player) {
        RayTraceResult hit = player.rayTraceBlocks(5);
        Shown old = shown.get(player.getUniqueId());
        ItemStack book = null;
        int slot = -1;
        if (hit != null && hit.getHitBlock() != null && hit.getHitBlock().getState(false) instanceof ChiseledBookshelf shelf
                && shelf.getBlockData() instanceof org.bukkit.block.data.Directional facing && facing.getFacing() == hit.getHitBlockFace()) {
            slot = shelf.getSlot(hit.getHitPosition().subtract(hit.getHitBlock().getLocation().toVector()));
            book = slot < 0 ? null : shelf.getInventory().getItem(slot);
        }
        if (Items.isEmpty(book)) {
            remove(player);
            return;
        }
        Location shelf = hit.getHitBlock().getLocation();
        if (old != null && old.display().isValid() && old.slot() == slot && old.shelf().equals(shelf) && old.book().equals(book)) {
            return;
        }
        remove(player);
        ItemStack copy = book.clone();
        TextDisplay display = shelf.getWorld().spawn(position(shelf, hit.getHitBlockFace(), slot), TextDisplay.class, text -> {
            text.setVisibleByDefault(false);
            text.setPersistent(false);
            text.setBillboard(Display.Billboard.CENTER);
            text.setBrightness(new Display.Brightness(15, 15));
            text.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.4F), new Quaternionf()));
            text.text(describe(copy));
        });
        player.showEntity(ReIndexed.get(), display);
        shown.put(player.getUniqueId(), new Shown(display, shelf, slot, copy));
    }

    /** In front of the book, just below its middle. Slots 0-2 are the top row, left to right as you face the shelf. */
    private static Location position(Location shelf, BlockFace face, int slot) {
        Vector out = face.getDirection(), right = new Vector(out.getZ(), 0, -out.getX());
        return shelf.toCenterLocation().add(out.clone().multiply(0.75)).add(right.multiply((slot % 3 - 1) * 0.3)).add(0, slot < 3 ? -0.08 : -0.55, 0);
    }

    static Component describe(ItemStack book) {
        Component text = book.effectiveName();
        if (book.getItemMeta() instanceof EnchantmentStorageMeta meta) {
            for (var e : meta.getStoredEnchants().entrySet()) {
                text = text.appendNewline().append(e.getKey().displayName(e.getValue()));
            }
            if (meta.getPersistentDataContainer().has(Items.TABLE_BOOK)) {
                text = text.appendNewline().append(Items.line("Table book: can't be copied", NamedTextColor.DARK_GRAY));
            }
        }
        return text;
    }

    void remove(Player player) {
        Shown old = shown.remove(player.getUniqueId());
        if (old != null) {
            old.display().remove();
        }
    }

    void clear() {
        shown.values().forEach(s -> s.display().remove());
        shown.clear();
    }
}
