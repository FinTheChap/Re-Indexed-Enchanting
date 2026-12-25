package com.finthechap.reindexed;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.ChiseledBookshelf;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.generator.structure.Structure;
import org.bukkit.generator.structure.StructurePiece;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/** Adds a chest to new swamp huts and an enchanting display to new stronghold libraries, once all chunks around them exist. */
final class Structures implements Listener {
    /** Size of a library with its walls. Its height is 6 or 11, and no other stronghold room is this wide and long. */
    private static final int LIBRARY_WIDTH = 14, LIBRARY_LENGTH = 15;

    @EventHandler
    public void onChunk(ChunkLoadEvent event) {
        if (!event.isNewChunk() || !event.getWorld().canGenerateStructures()) {
            return;
        }
        if (ReIndexed.get().getConfig().getBoolean("structures.swamp-hut-chest")) {
            find(event.getChunk(), Structure.SWAMP_HUT, Structures::addChest);
        }
        if (ReIndexed.get().getConfig().getBoolean("structures.stronghold-display")) {
            find(event.getChunk(), Structure.STRONGHOLD, Structures::addDisplay);
        }
    }

    private static void find(Chunk chunk, Structure structure, BiConsumer<World, BoundingBox> action) {
        for (GeneratedStructure generated : chunk.getStructures(structure)) {
            for (StructurePiece piece : generated.getPieces()) {
                BoundingBox box = piece.getBoundingBox();
                int minX = box.getMin().getBlockX() >> 4, maxX = box.getMax().getBlockX() >> 4, minZ = box.getMin().getBlockZ() >> 4, maxZ = box.getMax().getBlockZ() >> 4;
                if (chunk.getX() >= minX && chunk.getX() <= maxX && chunk.getZ() >= minZ && chunk.getZ() <= maxZ) {
                    whenComplete(chunk.getWorld(), minX, maxX, minZ, maxZ, () -> action.accept(chunk.getWorld(), box));
                }
            }
        }
    }

    /** The last new chunk of a room runs the action. */
    private static void whenComplete(World world, int minX, int maxX, int minZ, int maxZ, Runnable action) {
        List<CompletableFuture<Chunk>> chunks = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!world.isChunkGenerated(x, z)) {
                    return;
                }
                chunks.add(world.getChunkAtAsync(x, z, false));
            }
        }
        CompletableFuture.allOf(chunks.toArray(CompletableFuture[]::new)).thenRun(() -> Bukkit.getScheduler().runTask(ReIndexed.get(), action));
    }

    /** Next to the crafting table, on the other side than the cauldron. */
    static void addChest(World world, BoundingBox box) {
        for (int x = box.getMin().getBlockX(); x <= box.getMax().getBlockX(); x++) {
            for (int y = box.getMin().getBlockY(); y <= box.getMax().getBlockY(); y++) {
                for (int z = box.getMin().getBlockZ(); z <= box.getMax().getBlockZ(); z++) {
                    Block table = world.getBlockAt(x, y, z);
                    if (table.getType() != Material.CRAFTING_TABLE) {
                        continue;
                    }
                    for (BlockFace face : List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST)) {
                        Block spot = table.getRelative(face);
                        if (spot.isEmpty() && table.getRelative(face.getOppositeFace()).getType() == Material.CAULDRON) {
                            placeChest(spot);
                            return;
                        }
                    }
                }
            }
        }
    }

    private static void placeChest(Block spot) {
        var data = (org.bukkit.block.data.type.Chest) Material.CHEST.createBlockData();
        data.getFaces().stream().filter(face -> !spot.getRelative(face).getType().isOccluding() && spot.getRelative(face.getOppositeFace()).getType().isOccluding())
                .findFirst().ifPresent(data::setFacing);
        spot.setBlockData(data);
        Chest chest = (Chest) spot.getState();
        chest.setLootTable(Bukkit.getLootTable(new NamespacedKey("indexed", "chests/swamp_hut")));
        chest.update();
    }

    /** Obsidian where the enchanting table would go, between two columns with a chiseled bookshelf each, opposite the door. */
    static void addDisplay(World world, BoundingBox box) {
        int minX = box.getMin().getBlockX(), minZ = box.getMin().getBlockZ();
        int sizeX = box.getMax().getBlockX() - minX + 1, sizeZ = box.getMax().getBlockZ() - minZ + 1;
        boolean alongZ = sizeX == LIBRARY_WIDTH && sizeZ == LIBRARY_LENGTH;
        if (!alongZ && !(sizeX == LIBRARY_LENGTH && sizeZ == LIBRARY_WIDTH)) {
            return;
        }
        for (int turned = 0; turned < 4; turned++) {
            Room room = new Room(world, minX, box.getMin().getBlockY(), minZ, alongZ, (turned & 1) != 0, (turned & 2) != 0);
            // The door is off-center in one of the short walls, and the rest of these walls is stone bricks
            if (!room.at(5, 1, 0).getType().name().endsWith("STONE_BRICKS")) {
                if (room.at(6, 1, 13).getType() != Material.OBSIDIAN) {
                    room.at(6, 1, 13).setType(Material.OBSIDIAN);
                    column(room, 4, 5, 2);
                    column(room, 8, 7, 1);
                }
                return;
            }
        }
    }

    /** A room that can be turned and mirrored: x from side to side, z away from the door. */
    private record Room(World world, int minX, int minY, int minZ, boolean alongZ, boolean mirrored, boolean backwards) {
        Block at(int x, int y, int z) {
            int side = mirrored ? LIBRARY_WIDTH - 1 - x : x, length = backwards ? LIBRARY_LENGTH - 1 - z : z;
            return world.getBlockAt(minX + (alongZ ? side : length), minY + y, minZ + (alongZ ? length : side));
        }
    }

    private static void column(Room room, int x, int front, int books) {
        room.at(x, 1, 13).setType(Material.BOOKSHELF);
        room.at(x, 3, 13).setType(Material.BOOKSHELF);
        Block shelf = room.at(x, 2, 13);
        var data = (org.bukkit.block.data.type.ChiseledBookshelf) Material.CHISELED_BOOKSHELF.createBlockData();
        data.setFacing(shelf.getFace(room.at(front, 2, 13)));
        shelf.setBlockData(data);
        List<Enchantment> options = Loot.randomLoot().stream().filter(e -> !e.isCursed()).toList();
        int first = Loot.between(0, 6 - books);
        for (int i = 0; i < books; i++) {
            Enchantment enchantment = Loot.pick(options);
            ((ChiseledBookshelf) shelf.getState(false)).getInventory().setItem(first + i, ReIndexed.book(enchantment, Math.min(Loot.between(1, 2), enchantment.getMaxLevel())));
        }
    }
}
