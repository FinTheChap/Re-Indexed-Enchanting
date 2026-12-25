package com.finthechap.reindexed;

import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.List;

/** The same XP for every level, XP from natural sculk and more ores, and more of it back after dying. */
final class Experience implements Listener {
    /** Sculk placed by players, as positions in the chunk. */
    private static final NamespacedKey PLACED_SCULK = new NamespacedKey("indexed", "placed_sculk");
    private static final int DEATH_XP_PER_LEVEL = 7, MAX_DEATH_XP = 10000;

    private static boolean enabled(String setting) {
        return ReIndexed.get().getConfig().getBoolean("xp." + setting);
    }

    /** Minecraft would give the XP with its own price for the next level, so it gets nothing left to give. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onXp(PlayerExpChangeEvent event) {
        int perLevel = ReIndexed.get().getConfig().getInt("xp.per-level");
        if (!enabled("same-for-every-level") || perLevel < 1 || event.getAmount() <= 0) {
            return;
        }
        Player player = event.getPlayer();
        int amount = event.getAmount();
        event.setAmount(0);
        float bar = add(player.getExp(), amount, perLevel);
        int levels = (int) bar;
        player.setTotalExperience((int) Math.min(Integer.MAX_VALUE, (long) player.getTotalExperience() + amount));
        player.setExp(bar - levels);
        if (levels > 0) {
            player.giveExpLevels(levels);
        }
    }

    /** The bar (0 to 1) plus XP, in levels. Rounded, so that many small amounts add up to whole levels. */
    static float add(float bar, int amount, int perLevel) {
        return Math.round((bar * perLevel + amount) * 100F) / 100F / perLevel;
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        // 0 with the keepInventory game rule
        if (enabled("no-death-limit") && event.getDroppedExp() > 0) {
            event.setDroppedExp(Math.max(event.getDroppedExp(), Math.min(MAX_DEATH_XP, event.getEntity().getLevel() * DEATH_XP_PER_LEVEL)));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        boolean placed = block.getType() == Material.SCULK && mark(block, false);
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
            return;
        }
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        switch (block.getType()) {
            case SCULK -> {
                if (enabled("natural-sculk")) {
                    event.setExpToDrop(placed ? 0 : Math.max(1, event.getExpToDrop()));
                }
            }
            case COPPER_ORE, DEEPSLATE_COPPER_ORE, IRON_ORE, DEEPSLATE_IRON_ORE -> oreXp(event, tool, 1);
            case GOLD_ORE, DEEPSLATE_GOLD_ORE -> oreXp(event, tool, 2);
            default -> {
            }
        }
    }

    private static void oreXp(BlockBreakEvent event, ItemStack tool, int min) {
        if (enabled("more-ores") && event.isDropItems() && event.getBlock().isPreferredTool(tool) && !tool.containsEnchantment(Enchantment.SILK_TOUCH)) {
            event.setExpToDrop(event.getExpToDrop() + Loot.between(min, min + 2));
        }
    }

    // Placed sculk gives no XP, also after a piston moved it, so it can't be farmed

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (event.getBlockPlaced().getType() == Material.SCULK) {
            mark(event.getBlockPlaced(), true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPush(BlockPistonExtendEvent event) {
        move(event.getBlocks(), event.getDirection());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPull(BlockPistonRetractEvent event) {
        move(event.getBlocks(), event.getDirection());
    }

    private static void move(List<Block> blocks, BlockFace direction) {
        List<Block> placed = blocks.stream().filter(block -> block.getType() == Material.SCULK && mark(block, false)).toList();
        placed.forEach(block -> mark(block.getRelative(direction), true));
    }

    /** Sets or removes the mark, and returns whether there was one. */
    private static boolean mark(Block block, boolean placed) {
        Chunk chunk = block.getChunk();
        PersistentDataContainer data = chunk.getPersistentDataContainer();
        int[] marks = data.getOrDefault(PLACED_SCULK, PersistentDataType.INTEGER_ARRAY, new int[0]);
        int position = (block.getY() << 8) | (block.getX() & 15) << 4 | (block.getZ() & 15);
        boolean before = Arrays.stream(marks).anyMatch(mark -> mark == position);
        if (before != placed) {
            int[] now = placed ? Arrays.copyOf(marks, marks.length + 1) : Arrays.stream(marks).filter(mark -> mark != position).toArray();
            if (placed) {
                now[marks.length] = position;
            }
            if (now.length == 0) {
                data.remove(PLACED_SCULK);
            } else {
                data.set(PLACED_SCULK, PersistentDataType.INTEGER_ARRAY, now);
            }
        }
        return before;
    }
}
