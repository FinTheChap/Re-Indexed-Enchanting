package com.finthechap.reindexed;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.ChiseledBookshelf;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Letters fly from chiseled bookshelves to the enchanting table, in the color of an enchantment stored there. */
final class Letters implements Runnable {
    static final int PERIOD = 10;
    private static final int RANGE = 16, CHANCE = 10, FLIGHT = 30, DEFAULT_COLOR = 0xB060E0;
    private static final Key FONT = Key.key("minecraft", "alt");

    private final YamlConfiguration colors = YamlConfiguration.loadConfiguration(new InputStreamReader(ReIndexed.get().getResource("colors.yml"), StandardCharsets.UTF_8));

    @Override
    public void run() {
        Set<Block> tables = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            Location at = player.getLocation();
            for (int x = at.getBlockX() - RANGE >> 4; x <= at.getBlockX() + RANGE >> 4; x++) {
                for (int z = at.getBlockZ() - RANGE >> 4; z <= at.getBlockZ() + RANGE >> 4; z++) {
                    if (at.getWorld().isChunkLoaded(x, z)) {
                        for (BlockState state : at.getWorld().getChunkAt(x, z).getTileEntities(block -> block.getType() == Material.ENCHANTING_TABLE
                                && block.getLocation().distanceSquared(at) < RANGE * RANGE, false)) {
                            tables.add(state.getBlock());
                        }
                    }
                }
            }
        }
        tables.forEach(this::sendLetters);
    }

    private void sendLetters(Block table) {
        List<Block> shelves = new ArrayList<>();
        Offer.findShelves(table, shelves);
        for (Block shelf : shelves) {
            if (ThreadLocalRandom.current().nextInt(100) >= CHANCE) {
                continue;
            }
            List<Enchantment> stored = new ArrayList<>();
            for (ItemStack book : ((ChiseledBookshelf) shelf.getState(false)).getInventory()) {
                if (!Items.isEmpty(book) && book.getType() == Material.ENCHANTED_BOOK) {
                    stored.addAll(Items.enchantments(book).keySet());
                }
            }
            if (!stored.isEmpty()) {
                Enchantment enchantment = stored.get(ThreadLocalRandom.current().nextInt(stored.size()));
                send(shelf, table, colors.getInt(enchantment.getKey().toString(), DEFAULT_COLOR));
            }
        }
    }

    private static void send(Block shelf, Block table, int color) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location end = table.getLocation().add(0.5, 1.2, 0.5);
        // Starts in front of the shelf, on the table's side
        Location start = shelf.getLocation().toCenterLocation().add(random.nextDouble(-0.3, 0.3), random.nextDouble(-0.3, 0.3), random.nextDouble(-0.3, 0.3));
        start.add(end.toVector().subtract(start.toVector()).setY(0).normalize().multiply(0.8));
        TextDisplay letter = start.getWorld().spawn(start, TextDisplay.class, text -> {
            text.setPersistent(false);
            text.setBillboard(Display.Billboard.CENTER);
            text.setBrightness(new Display.Brightness(15, 15));
            text.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            text.setViewRange(0.4F);
            text.setTeleportDuration(FLIGHT);
            text.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.9F), new Quaternionf()));
            text.text(Component.text((char) random.nextInt('a', 'z' + 1), TextColor.color(color)).font(FONT));
        });
        // The flight only starts once players have seen the letter at the shelf
        letter.getScheduler().runDelayed(ReIndexed.get(), task -> letter.teleport(end), null, 2);
        letter.getScheduler().runDelayed(ReIndexed.get(), task -> letter.remove(), null, 2 + FLIGHT);
    }
}
