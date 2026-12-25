package com.finthechap.reindexed;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Display;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** The Crystal Globe block: an invisible barrier with our model shown inside it. Same rules as CrystalGlobeBlock in the mod. */
final class Globe {
    private static final NamespacedKey STAGE = new NamespacedKey("indexed", "globe_stage");
    private static final int FULL = 8;
    /** Our textures rename Luck to "Enchanted": a server can't add its own effect, and Luck can't be found in survival. */
    private static final PotionEffectType ENCHANTED = PotionEffectType.LUCK;

    private Globe() {
    }

    static ItemDisplay at(Block block) {
        return block.getType() != Material.BARRIER ? null : block.getWorld().getNearbyEntitiesByType(ItemDisplay.class, block.getLocation().toCenterLocation(), 0.1).stream()
                .filter(d -> d.getPersistentDataContainer().has(STAGE)).findFirst().orElse(null);
    }

    static void place(Block block) {
        block.setType(Material.BARRIER);
        block.getWorld().spawn(block.getLocation().toCenterLocation(), ItemDisplay.class, display -> setStage(display, 0));
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 1, 1);
    }

    private static void setStage(ItemDisplay display, int stage) {
        ItemStack model = Items.crystalGlobe();
        model.editMeta(meta -> meta.setItemModel(new NamespacedKey("indexed", "crystal_globe_" + stage)));
        display.setItemStack(model);
        // It glows brighter as it fills up, but can't light up its surroundings like in the mod
        Block block = display.getLocation().getBlock();
        display.setBrightness(stage == 0 ? null : new Display.Brightness(Math.max(Math.min(15, 2 * stage), block.getLightFromBlocks()), block.getLightFromSky()));
        display.getPersistentDataContainer().set(STAGE, PersistentDataType.INTEGER, stage);
    }

    private static int stage(ItemDisplay display) {
        return display.getPersistentDataContainer().getOrDefault(STAGE, PersistentDataType.INTEGER, 0);
    }

    private static void giveEffect(Player player) {
        player.addPotionEffect(new PotionEffect(ENCHANTED, config().getInt("crystal-globe.effect-seconds") * 20, 0));
        // Only the look and the timer of Luck are used, not its better loot
        player.getAttribute(Attribute.LUCK).removeModifier(NamespacedKey.minecraft("effect.luck"));
    }

    static boolean hasEffect(Player player) {
        return player.hasPotionEffect(ENCHANTED);
    }

    private static FileConfiguration config() {
        return ReIndexed.get().getConfig();
    }

    /** With an enchanted item: recycle it. With fuel: XP. With an empty hand: take the XP and the effect from a full globe. */
    static void use(Block block, ItemDisplay display, Player player) {
        if (!config().getBoolean("crystal-globe.enabled")) {
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        int stage = stage(display);
        if (Items.isEmpty(held)) {
            if (stage == FULL) {
                setStage(display, 0);
                sound(block, "indexed:harvest_crystal_globe", 1);
                block.getWorld().spawnParticle(Particle.ENCHANT, block.getLocation().toCenterLocation(), 60, 0.4, 0.4, 0.4);
                xp(block, config().getInt("crystal-globe.xp"));
                giveEffect(player);
                Advancements.award(player, "use_crystal_globe");
            }
        } else if (!Items.enchantments(held).isEmpty()) {
            if (stage == FULL) {
                return; // the levels would be lost for nothing
            }
            int recycled = recycle(player, held);
            if (recycled > 0) {
                used(block);
                // Every enchantment has a chance, but one item never fills more than one stage
                boolean fills = ThreadLocalRandom.current().ints(recycled, 0, 100).anyMatch(roll -> roll < config().getInt("crystal-globe.fill-chance"));
                if (fills) {
                    setStage(display, stage + 1);
                }
            }
        } else {
            int xp = config().getInt("crystal-globe.fuel." + (Items.id(held).isEmpty() ? held.getType().getKey().getKey() : Items.id(held)));
            if (xp > 0) {
                used(block);
                xp(block, xp);
                if (player.getGameMode() != GameMode.CREATIVE) {
                    held.subtract();
                }
            }
        }
    }

    /** Takes one level off every enchantment except curses. Returns how many there were. */
    private static int recycle(Player player, ItemStack held) {
        Map<Enchantment, Integer> enchantments = Items.enchantments(held);
        int recycled = (int) enchantments.keySet().stream().filter(e -> !e.isCursed()).count();
        if (recycled == 0) {
            return 0;
        }
        enchantments.replaceAll((e, level) -> e.isCursed() ? level : level - 1);
        enchantments.values().removeIf(level -> level == 0);
        ItemStack result = held.clone();
        Items.setEnchantments(result, enchantments);
        if (enchantments.isEmpty()) {
            Items.unmark(result);
            if (result.getType() == Material.ENCHANTED_BOOK) {
                result = result.withType(Material.BOOK);
            }
        }
        player.getInventory().setItemInMainHand(result);
        return recycled;
    }

    private static void used(Block block) {
        sound(block, "indexed:use_crystal_globe", 0.2f);
        block.getWorld().spawnParticle(Particle.BLOCK, block.getLocation().toCenterLocation(), 20, 0.25, 0.25, 0.25, Material.AMETHYST_BLOCK.createBlockData());
    }

    private static void sound(Block block, String sound, float volume) {
        block.getWorld().playSound(block.getLocation().toCenterLocation(), sound, SoundCategory.BLOCKS, volume, ThreadLocalRandom.current().nextFloat(0.8f, 1.2f));
    }

    private static void xp(Block block, int amount) {
        if (amount > 0) {
            block.getWorld().spawn(block.getLocation().toCenterLocation(), ExperienceOrb.class, orb -> orb.setExperience(amount));
        }
    }

    /** Full globes sparkle, and whir about once a minute. */
    static void ambience(Player player) {
        for (ItemDisplay display : player.getWorld().getNearbyEntitiesByType(ItemDisplay.class, player.getLocation(), 16, d -> stage(d) == FULL)) {
            player.spawnParticle(Particle.ENCHANT, display.getLocation(), 3, 0.4, 0.4, 0.4);
            if (ThreadLocalRandom.current().nextInt(60) == 0) {
                player.playSound(display.getLocation(), "indexed:crystal_globe_ambient", SoundCategory.BLOCKS, 2, ThreadLocalRandom.current().nextFloat(0.8f, 1.2f));
            }
        }
    }

    static void breakIt(Block block, ItemDisplay display, Player player) {
        display.remove();
        block.setType(Material.AIR);
        block.getWorld().playSound(block.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1, 1);
        if (player.getGameMode() != GameMode.CREATIVE) {
            block.getWorld().dropItemNaturally(block.getLocation().toCenterLocation(), Items.crystalGlobe());
        }
    }
}
