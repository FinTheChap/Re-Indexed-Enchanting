package com.finthechap.reindexed;

import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Books from librarians and master fishermen. Our datapack adds the trades with a marked, empty book, which gets its enchantment here. */
final class BookTrades implements Listener {
    private static final NamespacedKey TRADE = new NamespacedKey("indexed", "trade");
    private static final int MASTER_RANGE = 48, MASTER_LEVEL = 5;

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTrade(VillagerAcquireTradeEvent event) {
        if (event.getEntity() instanceof Villager villager && !kind(event.getRecipe()).isEmpty()) {
            MerchantRecipe trade = finish(villager, event.getRecipe());
            if (trade == null) {
                event.setCancelled(true);
            } else {
                event.setRecipe(trade);
            }
        }
    }

    /** Paper sends no event for villagers that got their trades before they were in the world, so check again before a player sees them. */
    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        if (event.getInventory() instanceof MerchantInventory inventory && inventory.getMerchant() instanceof Villager villager
                && villager.getRecipes().stream().anyMatch(trade -> !kind(trade).isEmpty())) {
            villager.setRecipes(villager.getRecipes().stream().map(trade -> kind(trade).isEmpty() ? trade : finish(villager, trade)).filter(Objects::nonNull).toList());
        }
    }

    private static String kind(MerchantRecipe trade) {
        return trade.getResult().getPersistentDataContainer().getOrDefault(TRADE, PersistentDataType.STRING, "");
    }

    /** Null if no book fits. */
    private static MerchantRecipe finish(Villager villager, MerchantRecipe trade) {
        ItemStack book = switch (kind(trade)) {
            case "novice" -> book(Loot.enchantments("trades/" + Biomes.of(villager)), 1, 1);
            case "random" -> book(Loot.enchantments("trades/random"), 1, 2);
            case "master" -> book(notSoldNearby(villager, Loot.enchantments("trades/" + Biomes.of(villager))), 2, 3);
            default -> book(Loot.enchantments("trades/fisherman"), 2, 3);
        };
        if (book == null) {
            return null;
        }
        MerchantRecipe result = new MerchantRecipe(book, trade.getUses(), trade.getMaxUses(), trade.hasExperienceReward(), trade.getVillagerExperience(),
                trade.getPriceMultiplier(), trade.getDemand(), trade.getSpecialPrice(), trade.shouldIgnoreDiscounts());
        result.setIngredients(List.of(new ItemStack(Material.EMERALD, price(book)), new ItemStack(Material.BOOK)));
        return result;
    }

    private static ItemStack book(List<Enchantment> options, int min, int max) {
        if (options.isEmpty()) {
            return null;
        }
        Enchantment enchantment = Loot.pick(options);
        return ReIndexed.book(enchantment, Math.min(Loot.between(min, max), enchantment.getMaxLevel()));
    }

    /** The same prices as Minecraft's enchanted books. */
    private static int price(ItemStack book) {
        var enchantment = Items.enchantments(book).entrySet().iterator().next();
        int level = enchantment.getValue(), price = 2 + Loot.between(0, 4 + level * 10) + 3 * level;
        boolean twice = Loot.tagged(TagKey.create(RegistryKey.ENCHANTMENT, Key.key("double_trade_price"))).contains(enchantment.getKey());
        return Math.min(64, twice ? 2 * price : price);
    }

    /** Leaves out the last book of other master librarians nearby, unless they sell everything. */
    private static List<Enchantment> notSoldNearby(Villager villager, List<Enchantment> options) {
        Set<Enchantment> sold = new HashSet<>();
        for (Villager other : villager.getLocation().getNearbyEntitiesByType(Villager.class, MASTER_RANGE)) {
            if (other.equals(villager) || other.getProfession() != Villager.Profession.LIBRARIAN || other.getVillagerLevel() < MASTER_LEVEL) {
                continue;
            }
            other.getRecipes().reversed().stream().map(MerchantRecipe::getResult).filter(stack -> stack.getType() == Material.ENCHANTED_BOOK)
                    .findFirst().ifPresent(stack -> sold.addAll(Items.enchantments(stack).keySet()));
        }
        List<Enchantment> left = new ArrayList<>(options);
        left.removeAll(sold);
        return left.isEmpty() ? options : left;
    }
}
