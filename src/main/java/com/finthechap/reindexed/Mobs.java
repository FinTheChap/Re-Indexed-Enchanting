package com.finthechap.reindexed;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.AbstractSkeleton;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Piglin;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Set;

/** More varied armor and weapons for new mobs, as often as in Minecraft, better drops, and more XP from mobs of the night. */
final class Mobs implements Listener {
    private static final NamespacedKey NIGHT = new NamespacedKey("indexed", "night_spawn");
    /** Not spawners, commands and other plugins: their mobs may have gear that someone chose. */
    private static final Set<SpawnReason> RANDOM_GEAR = Set.of(SpawnReason.NATURAL, SpawnReason.CHUNK_GEN, SpawnReason.JOCKEY, SpawnReason.REINFORCEMENTS, SpawnReason.VILLAGE_INVASION);
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final List<String> MATERIALS = List.of("LEATHER", "COPPER", "GOLDEN", "CHAINMAIL", "IRON", "DIAMOND");
    /** What Minecraft gives to zombies. */
    private static final Set<Material> ZOMBIE_DEFAULTS = Set.of(Material.IRON_SWORD, Material.IRON_SPEAR, Material.IRON_SHOVEL);
    private static final List<Material> ZOMBIE_WEAPONS = List.of(Material.IRON_SWORD, Material.IRON_SPEAR, Material.IRON_SHOVEL, Material.IRON_AXE, Material.IRON_PICKAXE,
            Material.COPPER_SWORD, Material.COPPER_SPEAR, Material.COPPER_AXE, Material.GOLDEN_SWORD, Material.GOLDEN_AXE, Material.STONE_SWORD, Material.STONE_AXE);
    private static final List<Material> SKELETON_WEAPONS = List.of(Material.STONE_SWORD, Material.COPPER_SWORD, Material.GOLDEN_SWORD, Material.IRON_SWORD, Material.STONE_AXE);
    private static final float DEFAULT_DROP_CHANCE = 0.085F;

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }
        var config = ReIndexed.get().getConfig();
        if (config.getBoolean("mobs.varied-gear") && RANDOM_GEAR.contains(event.getSpawnReason())) {
            varyGear(mob, config.getInt("mobs.trim-chance"), config.getInt("mobs.skeleton-melee-chance"));
        }
        int dropChance = config.getInt("mobs.drop-chance");
        if (dropChance > 0) {
            EntityEquipment gear = mob.getEquipment();
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (mob.canUseEquipmentSlot(slot) && gear.getDropChance(slot) == DEFAULT_DROP_CHANCE) {
                    gear.setDropChance(slot, Math.min(dropChance, 100) / 100F);
                }
            }
        }
        if (event.getSpawnReason() == SpawnReason.NATURAL && mob instanceof Enemy && isNight(mob.getWorld()) && mob.getLocation().getBlock().getLightFromSky() == 15) {
            mob.getPersistentDataContainer().set(NIGHT, PersistentDataType.BOOLEAN, true);
        }
    }

    /** Not during thunderstorms, which are only dark. */
    private static boolean isNight(World world) {
        return world.getEnvironment() == World.Environment.NORMAL && isNight(world.getTime());
    }

    /** From when monsters stop burning until they start again. */
    static boolean isNight(long time) {
        return time >= 12542 && time < 23460;
    }

    static void varyGear(Mob mob, int trimChance, int meleeChance) {
        boolean mix = mob instanceof Zombie || mob instanceof AbstractSkeleton;
        if (!mix && !(mob instanceof Piglin)) {
            return;
        }
        EntityEquipment gear = mob.getEquipment();
        for (EquipmentSlot slot : ARMOR) {
            ItemStack armor = gear.getItem(slot);
            String name = armor.getType().name();
            int end = name.lastIndexOf('_');
            if (end < 0 || !MATERIALS.contains(name.substring(0, end))) {
                continue; // nothing, or a Halloween pumpkin
            }
            if (mix) {
                armor = armor.withType(Material.valueOf(randomMaterial() + name.substring(end)));
            }
            if (Loot.chance(trimChance)) {
                var trims = RegistryAccess.registryAccess();
                ArmorTrim trim = new ArmorTrim(Loot.pick(trims.getRegistry(RegistryKey.TRIM_MATERIAL).stream().toList()), Loot.pick(trims.getRegistry(RegistryKey.TRIM_PATTERN).stream().toList()));
                armor.editMeta(ArmorMeta.class, meta -> meta.setTrim(trim));
            }
            gear.setItem(slot, armor, true);
        }
        Material held = gear.getItemInMainHand().getType();
        if (mob instanceof Zombie && ZOMBIE_DEFAULTS.contains(held)) {
            gear.setItemInMainHand(swap(gear.getItemInMainHand(), Loot.pick(ZOMBIE_WEAPONS)), true);
        } else if (mob instanceof AbstractSkeleton && held == Material.BOW && Loot.chance(meleeChance)) {
            gear.setItemInMainHand(swap(gear.getItemInMainHand(), Loot.pick(SKELETON_WEAPONS)), true);
        }
    }

    /** Minecraft's odds for a whole set, but for each piece. */
    private static String randomMaterial() {
        int type = Loot.between(0, 2);
        for (int i = 0; i < 3; i++) {
            if (Math.random() < 0.1087) {
                type++;
            }
        }
        return MATERIALS.get(type);
    }

    /** Keeps the enchantments that fit the new weapon. */
    private static ItemStack swap(ItemStack old, Material type) {
        ItemStack weapon = new ItemStack(type);
        old.getEnchantments().forEach((enchantment, level) -> {
            if (enchantment.canEnchantItem(weapon)) {
                weapon.addUnsafeEnchantment(enchantment, level);
            }
        });
        return weapon;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(NIGHT)) {
            event.setDroppedExp(event.getDroppedExp() * Math.max(1, ReIndexed.get().getConfig().getInt("xp.night-mobs")));
        }
    }
}
