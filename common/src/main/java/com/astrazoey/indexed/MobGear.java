package com.astrazoey.indexed;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;

import java.util.List;

/** More varied armor and weapons for newly spawned mobs, as often as in vanilla. */
public final class MobGear {


    private static final List<Item> ZOMBIE_WEAPONS = List.of(
            Items.IRON_SWORD, Items.IRON_SPEAR, Items.IRON_SHOVEL, Items.IRON_AXE, Items.IRON_PICKAXE,
            Items.COPPER_SWORD, Items.COPPER_SPEAR, Items.COPPER_AXE, Items.GOLDEN_SWORD, Items.GOLDEN_AXE,
            Items.STONE_SWORD, Items.STONE_AXE);
    private static final List<Item> SKELETON_WEAPONS = List.of(
            Items.STONE_SWORD, Items.COPPER_SWORD, Items.GOLDEN_SWORD, Items.IRON_SWORD, Items.STONE_AXE);

    private MobGear() {
    }

    /** Vanilla's roll for a whole set: 0 leather, 1 copper, 2 gold, 3 chainmail, 4 iron, 5 diamond. */
    public static int randomArmorType(RandomSource random) {
        int type = random.nextInt(3);
        for (int i = 0; i < 3; i++) {
            if (random.nextFloat() < 0.1087F) {
                type++;
            }
        }
        return type;
    }

    public static ItemStack maybeTrim(ItemStack armor, HolderLookup.Provider registries, RandomSource random) {
        if (MechanicSettings.get().varied_mob_gear && random.nextInt(100) < MechanicSettings.get().armor_trim_chance) {
            var materials = registries.lookupOrThrow(Registries.TRIM_MATERIAL).listElements().toList();
            var patterns = registries.lookupOrThrow(Registries.TRIM_PATTERN).listElements().toList();
            if (!materials.isEmpty() && !patterns.isEmpty()) {
                armor.set(DataComponents.TRIM, new ArmorTrim(materials.get(random.nextInt(materials.size())), patterns.get(random.nextInt(patterns.size()))));
            }
        }
        return armor;
    }

    public static ItemStack zombieWeapon(RandomSource random) {
        return new ItemStack(ZOMBIE_WEAPONS.get(random.nextInt(ZOMBIE_WEAPONS.size())));
    }

    public static ItemStack skeletonWeapon(ItemStack bow, RandomSource random) {
        return MechanicSettings.get().varied_mob_gear && random.nextInt(100) < MechanicSettings.get().skeleton_melee_chance ? new ItemStack(SKELETON_WEAPONS.get(random.nextInt(SKELETON_WEAPONS.size()))) : bow;
    }
}
