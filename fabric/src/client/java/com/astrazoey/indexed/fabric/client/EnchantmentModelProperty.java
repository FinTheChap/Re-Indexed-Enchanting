package com.astrazoey.indexed.fabric.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;

/** Picks an enchanted book's cover: its highest enchantment, then alphabetical. */
public record EnchantmentModelProperty() implements SelectItemModelProperty<Identifier> {

    public static final Type<EnchantmentModelProperty, Identifier> TYPE =
            Type.create(MapCodec.unit(new EnchantmentModelProperty()), Identifier.CODEC);

    @Override
    public @Nullable Identifier get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
        return stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet().stream()
                .min(Comparator.<Object2IntMap.Entry<Holder<Enchantment>>>comparingInt(e -> -e.getIntValue())
                        .thenComparing(e -> e.getKey().getRegisteredName()))
                .flatMap(e -> e.getKey().unwrapKey())
                .map(key -> key.identifier())
                .orElse(null);
    }

    @Override
    public Codec<Identifier> valueCodec() {
        return Identifier.CODEC;
    }

    @Override
    public Type<EnchantmentModelProperty, Identifier> type() {
        return TYPE;
    }
}
