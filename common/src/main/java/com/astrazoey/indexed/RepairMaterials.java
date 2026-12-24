package com.astrazoey.indexed;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** Vanilla gear that Indexed gives its own repair material. Other gear keeps the one from its item class. */
public final class RepairMaterials {
    private static final Map<Item, Item> MATERIALS = new HashMap<>();

    static {
        set(Items.NETHERITE_SCRAP, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_HOE,
                Items.NETHERITE_SHOVEL, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
        set(Items.PRISMARINE_SHARD, Items.TRIDENT);
        set(Items.STRING, Items.BOW, Items.CROSSBOW, Items.FISHING_ROD);
    }

    private RepairMaterials() {
    }

    private static void set(Item material, Item... gear) {
        for (Item item : gear) {
            MATERIALS.put(item, material);
        }
    }

    public static boolean repairs(ItemStack gear, ItemStack ingredient) {
        Item material = MATERIALS.get(gear.getItem());
        return material != null ? ingredient.is(material) : gear.getItem().isValidRepairItem(gear, ingredient);
    }
}
