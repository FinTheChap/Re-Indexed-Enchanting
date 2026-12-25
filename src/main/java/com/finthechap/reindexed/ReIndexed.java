package com.finthechap.reindexed;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.ChiseledBookshelf;
import org.bukkit.block.data.Directional;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.InputStream;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public final class ReIndexed extends JavaPlugin implements Listener {
    private final ShelfText shelfText = new ShelfText();
    private PackServer pack;

    static ReIndexed get() {
        return getPlugin(ReIndexed.class);
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getConfig().getDefaults().getKeys(false).stream().anyMatch(key -> !getConfig().contains(key, true))) { // written by an older version: add the new settings
            getConfig().options().copyDefaults(true);
            saveConfig();
        }
        try (InputStream in = getResource("pack.zip")) {
            pack = new PackServer(in.readAllBytes(), getServer().getIp(), getConfig().getInt("pack-port"), getConfig().getString("pack-url", ""));
        } catch (Exception e) {
            getSLF4JLogger().error("Players won't get the textures: port {} could not be used", getConfig().getInt("pack-port"), e);
        }
        addRecipes();
        getServer().getPluginManager().registerEvents(this, this);
        for (Listener listener : List.of(new Workstations(), new Loot(), new Fishing(), new BookTrades(), new Structures(), new Mobs(), new Experience(), new Enchantments(), new Advancements(), new Combat())) {
            getServer().getPluginManager().registerEvents(listener, this);
        }
        getServer().getScheduler().runTaskTimer(this, () -> getServer().getOnlinePlayers().forEach(Globe::ambience), 20, 20);
        getServer().getScheduler().runTaskTimer(this, shelfText, 1, 2);
        if (getConfig().getBoolean("coloured-letters")) {
            getServer().getScheduler().runTaskTimer(this, new Letters(), Letters.PERIOD, Letters.PERIOD);
        }
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> event.registrar().register("reindexed", "Test items and a test enchanting room", new TestCommand()));
    }

    @Override
    public void onDisable() {
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof EnchantMenu menu) {
                menu.closed(); // listeners no longer run here, so give the items back directly
                player.closeInventory();
            }
        }
        shelfText.clear();
        if (pack != null) {
            pack.stop();
        }
    }

    private void addRecipes() {
        ShapedRecipe book = new ShapedRecipe(new NamespacedKey("indexed", Items.GILDED_BOOK), Items.gildedBook()).shape(" g ", "gBg", " g ");
        book.setIngredient('g', Material.GOLD_INGOT).setIngredient('B', Material.BOOK);
        ShapedRecipe globe = new ShapedRecipe(new NamespacedKey("indexed", Items.CRYSTAL_GLOBE), Items.crystalGlobe()).shape("aga", "gdg", "aia");
        globe.setIngredient('a', Material.AMETHYST_SHARD).setIngredient('g', Material.GLASS).setIngredient('d', Material.DIAMOND).setIngredient('i', Material.IRON_INGOT);
        ShapelessRecipe vitalis = new ShapelessRecipe(new NamespacedKey("indexed", Items.VITALIS), Items.vitalis().asQuantity(4));
        vitalis.addIngredient(Material.AMETHYST_SHARD).addIngredient(Material.COPPER_INGOT).addIngredient(Material.LAPIS_LAZULI);
        getServer().addRecipe(book);
        getServer().addRecipe(globe);
        getServer().addRecipe(vitalis);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (pack != null) {
            pack.send(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        shelfText.remove(event.getPlayer());
    }

    /** Our items are normal ones underneath: a Gilded Book must not work as a book, or Vitalis as an echo shard. */
    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (hasOurItem(event.getInventory().getMatrix())) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof org.bukkit.block.Crafter crafter && hasOurItem(crafter.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }

    private static boolean hasOurItem(ItemStack[] items) {
        return Arrays.stream(items).anyMatch(stack -> !Items.id(stack).isEmpty());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        Player player = event.getPlayer();
        if (block == null || event.useInteractedBlock() == org.bukkit.event.Event.Result.DENY || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        ItemDisplay globe = Globe.at(block);
        if (globe != null) {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
                    Globe.breakIt(block, globe, player);
                } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                    Globe.use(block, globe, player);
                }
            }
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (event.getItem() != null && event.getItem().getType() == Material.IRON_BLOCK && !player.isSneaking() && Workstations.repairAnvil(block)) {
            event.setCancelled(true);
            if (player.getGameMode() != GameMode.CREATIVE) {
                event.getItem().subtract();
            }
            return;
        }
        boolean placing = player.isSneaking() && event.getItem() != null;
        if (block.getType() == Material.ENCHANTING_TABLE && !placing) {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                new EnchantMenu(player, block);
            }
        } else if (Items.id(event.getItem()).equals(Items.CRYSTAL_GLOBE) && (placing || !block.getType().isInteractable())) {
            event.setCancelled(true);
            Block target = block.isReplaceable() ? block : block.getRelative(event.getBlockFace());
            if (target.isReplaceable() && target.getWorld().getNearbyEntitiesByType(org.bukkit.entity.LivingEntity.class, target.getLocation().toCenterLocation(), 0.5).isEmpty()) {
                Globe.place(target);
                if (player.getGameMode() != GameMode.CREATIVE) {
                    event.getItem().subtract();
                }
            }
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof EnchantMenu menu) {
            menu.click(event);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof EnchantMenu && event.getRawSlots().stream().anyMatch(slot -> slot < 27)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof EnchantMenu menu) {
            menu.closed();
        }
    }

    static ItemStack book(Enchantment enchantment, int level) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        book.editMeta(EnchantmentStorageMeta.class, meta -> meta.addStoredEnchant(enchantment, level, true));
        return book;
    }

    /** /reindexed items gives one of everything, /reindexed room builds a small enchanting room in front of you. */
    private static final class TestCommand implements BasicCommand {
        @Override
        public String permission() {
            return "reindexed.test";
        }

        @Override
        public Collection<String> suggest(CommandSourceStack source, String[] args) {
            return List.of("items", "room");
        }

        @Override
        public void execute(CommandSourceStack source, String[] args) {
            if (!(source.getExecutor() instanceof Player player) || args.length != 1 || !suggest(source, args).contains(args[0])) {
                source.getSender().sendMessage(Component.text("Use /reindexed items or /reindexed room in the game"));
            } else if (args[0].equals("items")) {
                player.getInventory().addItem(new ItemStack(Material.DIAMOND_SWORD), new ItemStack(Material.LAPIS_LAZULI, 64), new ItemStack(Material.BOOK, 8),
                        Items.gildedBook().asQuantity(8), Items.vitalis().asQuantity(8), Items.crystalGlobe(), new ItemStack(Material.DIAMOND_CHESTPLATE), book(Enchantment.SHARPNESS, 5));
                player.setLevel(Math.max(player.getLevel(), 40));
            } else {
                room(player);
            }
        }

        private static void room(Player player) {
            Block table = player.getLocation().getBlock().getRelative(0, 0, -4);
            for (int x = -2; x <= 2; x++) {
                for (int y = 0; y <= 2; y++) {
                    for (int z = -2; z <= 2; z++) {
                        if (!table.getRelative(x, y, z).isReplaceable()) {
                            player.sendMessage(Component.text("There isn't enough space north of you. Stand on open, flat ground and try again."));
                            return;
                        }
                    }
                }
            }
            table.setType(Material.ENCHANTING_TABLE);
            for (int y = 0; y < 2; y++) {
                for (int i = -2; i <= 2; i++) {
                    if (y == 0 || Math.abs(i) == 2) {
                        table.getRelative(i, y, -2).setType(Material.BOOKSHELF);
                    }
                    if (i > -2 && i < 2) {
                        table.getRelative(-2, y, i).setType(Material.BOOKSHELF);
                        table.getRelative(2, y, i).setType(Material.BOOKSHELF);
                    }
                }
            }
            Enchantment[] books = {Enchantment.SHARPNESS, Enchantment.LOOTING, Enchantment.UNBREAKING, Enchantment.FIRE_ASPECT, Enchantment.PROTECTION, Enchantment.THORNS,
                    Enchantment.MENDING, Enchantment.KNOCKBACK, Enchantment.SWEEPING_EDGE, Enchantment.EFFICIENCY, Enchantment.FORTUNE, Enchantment.POWER,
                    Enchantment.SMITE, Enchantment.FEATHER_FALLING, Enchantment.SHARPNESS, Enchantment.LOOTING, Enchantment.PROTECTION, Enchantment.LURE};
            for (int i = 0; i < books.length; i++) {
                Block shelf = table.getRelative(i / 6 - 1, 1, -2);
                if (i % 6 == 0) {
                    shelf.setType(Material.CHISELED_BOOKSHELF);
                    Directional data = (Directional) shelf.getBlockData();
                    data.setFacing(BlockFace.SOUTH);
                    shelf.setBlockData(data);
                }
                ((ChiseledBookshelf) shelf.getState(false)).getInventory().setItem(i % 6, book(books[i], 5 - i % 3));
            }
            player.sendMessage(Component.text("Done. Look at the books on the shelves, then right-click the enchanting table."));
        }
    }
}
