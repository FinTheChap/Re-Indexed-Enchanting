package com.finthechap.reindexed;

import io.papermc.paper.world.MoonPhase;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;

import java.util.Collection;
import java.util.List;
import java.util.random.RandomGenerator;

/** New catches: four groups, finds and books that fit the biome, bait, and better luck in rain or with Conduit Power. */
final class Fishing implements Listener {
    private static final int MAX_SEA_LUCK = 8, WEATHER_BOOST = 2, MAX_POWER = 4;
    private static final NamespacedKey RAIN = new NamespacedKey("indexed", "rain");
    private static final RandomGenerator RANDOM = RandomGenerator.getDefault();

    /** The bobber only counts as being in the rain at the top of a wave, so look more often than once. */
    @EventHandler(ignoreCancelled = true)
    public void onCast(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.FISHING) {
            FishHook hook = event.getHook();
            hook.getScheduler().runAtFixedRate(ReIndexed.get(), task -> {
                if (hook.getState() == FishHook.HookState.BOBBING && hook.isInRain()) {
                    hook.getPersistentDataContainer().set(RAIN, PersistentDataType.BOOLEAN, true);
                    task.cancel();
                }
            }, null, 1, 1);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item caught) || !enabled("enabled")) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack bait = player.getInventory().getItemInOffHand();
        int power = enabled("bait") ? bait(bait) + (isFullMoon(player.getWorld()) ? 1 : 0) : 0;
        ItemStack rod = player.getInventory().getItem(event.getHand() == null ? EquipmentSlot.HAND : event.getHand());
        ItemStack found = roll(event.getHook(), seaLuck(rod.getEnchantmentLevel(Enchantment.LUCK_OF_THE_SEA), enabled("weather-boost")
                        && event.getHook().getPersistentDataContainer().getOrDefault(RAIN, PersistentDataType.BOOLEAN, false),
                enabled("weather-boost") && player.hasPotionEffect(PotionEffectType.CONDUIT_POWER)), power);
        if (found == null) {
            return;
        }
        caught.setItemStack(found);
        if (found.getType() == Material.ENCHANTED_BOOK) {
            Advancements.award(player, "fish_enchanted_book");
        }
        if (enabled("bait") && bait(bait) > 0) {
            Advancements.award(player, "use_bait");
            if (power >= MAX_POWER) {
                Advancements.award(player, "full_bait_power");
            }
            if (player.getGameMode() != GameMode.CREATIVE) {
                bait.subtract();
            }
        }
    }

    private static boolean enabled(String setting) {
        return ReIndexed.get().getConfig().getBoolean("fishing." + setting);
    }

    static ItemStack roll(FishHook hook, int seaLuck, int power) {
        return roll(hook.getLocation(), hook.isInOpenWater(), seaLuck, power);
    }

    static ItemStack roll(Location at, boolean openWater, int seaLuck, int power) {
        int[] weights = weights(seaLuck + power, openWater);
        String biome = Biomes.fishing(at);
        String table = switch (weighted(weights)) {
            case 0 -> "gameplay/fishing/vanilla_fish";
            case 1 -> "gameplay/fishing/vanilla_junk";
            case 2 -> "gameplay/fishing/mid_tier";
            default -> switch (weighted(17, 35, 48)) {
                case 0 -> "";
                case 1 -> "gameplay/fishing/biome/" + biome;
                default -> "gameplay/fishing/vanilla_treasure";
            };
        };
        if (table.isEmpty()) {
            return book(biome, power, 5);
        }
        Collection<ItemStack> loot = Loot.roll(table, at, seaLuck + power);
        ItemStack found = loot.isEmpty() ? null : loot.iterator().next();
        if (found != null && (found.getType() == Material.BOOK || found.getType() == Material.ENCHANTED_BOOK)) {
            return book(biome, power, table.endsWith("mid_tier") ? 1 : 5);
        }
        return found;
    }

    /** Fish, junk, mid-tier and treasure. Luck makes the last two likelier, and they need open water. */
    static int[] weights(int luck, boolean openWater) {
        return new int[]{Math.max(0, 70 - luck), Math.max(0, 15 - luck), openWater ? 10 + 2 * luck : 0, openWater ? 5 + 2 * luck : 0};
    }

    private static int weighted(int... weights) {
        int roll = RANDOM.nextInt(java.util.Arrays.stream(weights).sum()), i = 0;
        while (roll >= weights[i]) {
            roll -= weights[i++];
        }
        return i;
    }

    /** Half of the books have an enchantment of the biome, the others a random one. */
    private static ItemStack book(String biome, int power, int limit) {
        List<Enchantment> options = Loot.chance(50) ? Loot.enchantments(biome.equals("sea") ? "structure_books/fishing" : "trades/" + biome) : List.of();
        Enchantment enchantment = Loot.pick(options.isEmpty() ? Loot.randomLoot() : options);
        int level = Loot.between(minBookLevel(power), maxBookLevel(power));
        return ReIndexed.book(enchantment, Math.min(level, Math.min(limit, enchantment.getMaxLevel())));
    }

    static int minBookLevel(int power) {
        return 1 + power / 3;
    }

    static int maxBookLevel(int power) {
        return 2 + power / 2;
    }

    /** Levels above 8, only possible with commands, stay as they are. */
    static int seaLuck(int enchantment, boolean rain, boolean conduit) {
        return Math.max(enchantment, Math.min(MAX_SEA_LUCK, enchantment + (rain ? WEATHER_BOOST : 0) + (conduit ? WEATHER_BOOST : 0)));
    }

    /** 1 to 3 for bait (item tags indexed:bait/...), 0 for anything else. */
    static int bait(ItemStack stack) {
        for (int power = 3; power > 0; power--) {
            Tag<Material> tag = Bukkit.getTag(Tag.REGISTRY_ITEMS, new NamespacedKey("indexed", "bait/" + power), Material.class);
            if (tag != null && tag.isTagged(stack.getType()) && Items.id(stack).isEmpty()) {
                return power;
            }
        }
        return 0;
    }

    private static boolean isFullMoon(World world) {
        return !world.isDayTime() && world.getMoonPhase() == MoonPhase.FULL_MOON;
    }
}
