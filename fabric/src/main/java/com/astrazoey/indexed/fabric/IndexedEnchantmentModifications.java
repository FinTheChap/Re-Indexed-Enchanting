package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.compat.DungeonsAndTaverns;
import com.astrazoey.indexed.mixin.EnchantmentBuilderAccessor;
import com.astrazoey.indexed.registry.IndexedEnchantmentComponents;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.minecraft.advancements.predicates.DamageSourcePredicate;
import net.minecraft.advancements.predicates.TagPredicate;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.AddValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect;
import net.minecraft.world.item.enchantment.effects.Ignite;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.DamageSourceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Vanilla enchantment changes: level V caps, no mutual exclusivity (except Fortune/Silk Touch),
 * rarity (weight) changes, and the optional enchantment nerfs.
 */
public final class IndexedEnchantmentModifications {

    /** Raised to level V and made compatible with everything. */
    private static final Set<ResourceKey<Enchantment>> LEVEL_FIVE = Set.of(
            Enchantments.AQUA_AFFINITY, Enchantments.CHANNELING, Enchantments.BREACH, Enchantments.WIND_BURST,
            Enchantments.LUNGE, Enchantments.LOOTING, Enchantments.FEATHER_FALLING, Enchantments.DEPTH_STRIDER,
            Enchantments.FIRE_ASPECT, Enchantments.FROST_WALKER, Enchantments.LUCK_OF_THE_SEA, Enchantments.LURE,
            Enchantments.POWER, Enchantments.FIRE_PROTECTION, Enchantments.PROJECTILE_PROTECTION,
            Enchantments.BLAST_PROTECTION, Enchantments.RESPIRATION, Enchantments.RIPTIDE, Enchantments.SOUL_SPEED,
            Enchantments.SWEEPING_EDGE, Enchantments.THORNS, Enchantments.UNBREAKING);

    /** Already level V in vanilla; only exclusivity is cleared. */
    private static final Set<ResourceKey<Enchantment>> CLEAR_EXCLUSIVE_ONLY = Set.of(
            Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS, Enchantments.DENSITY, Enchantments.EFFICIENCY);

    private IndexedEnchantmentModifications() {
    }

    public static void register() {
        EnchantmentEvents.MODIFY_WITH_LOOKUP.register((key, builder, source, registryLookup) -> modify(key, builder, registryLookup));
    }

    private static void modify(ResourceKey<Enchantment> key, Enchantment.Builder builder, RegistryOps.RegistryInfoLookup registryLookup) {
        // Fires for every enchantment from every pack and mod, so Dungeons and Taverns' (optional) ones arrive here too
        if (DungeonsAndTaverns.isDntEnchantment(key)) {
            DungeonsAndTavernsEnchantments.modify(key, builder, registryLookup);
            return;
        }

        EnchantmentBuilderAccessor accessor = (EnchantmentBuilderAccessor) builder;
        boolean nerfs = CommonClass.getConfig().isEnableEnchantmentNerfs();

        if (LEVEL_FIVE.contains(key)) {
            setMaxLevel(accessor, 5);
            clearExclusiveEnchantments(builder);
        } else if (CLEAR_EXCLUSIVE_ONLY.contains(key)) {
            clearExclusiveEnchantments(builder);
        }

        if (Enchantments.SHARPNESS.equals(key)) {
            if (nerfs) {
                clearEffects(accessor);
                accessor.indexed$invokeGetEffectsList(EnchantmentEffectComponents.DAMAGE).add(new ConditionalEffect<>(
                        new AddValue(LevelBasedValue.perLevel(1.0F, 0.4F)), Optional.empty()));
            }
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.BLAST_PROTECTION.equals(key)) {
            // Still protects from explosions, but no longer from their knockback
            if (MechanicSettings.get().blast_protection_change) {
                accessor.indexed$getEffectLists().remove(EnchantmentEffectComponents.ATTRIBUTES);
                accessor.indexed$getEffectMap().set(EnchantmentEffectComponents.ATTRIBUTES, null);
            }
        } else if (Enchantments.FLAME.equals(key)) {
            setMaxLevel(accessor, 5);
            if (nerfs) {
                clearEffects(accessor);
                accessor.indexed$invokeGetEffectsList(EnchantmentEffectComponents.PROJECTILE_SPAWNED).add(new ConditionalEffect<>(
                        new Ignite(LevelBasedValue.perLevel(160.0F, 40.0F)), Optional.empty()));
            }
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.IMPALING.equals(key)) {
            setWeightAndMaxLevel(accessor, 5, 5); // Uncommon
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.INFINITY.equals(key)) {
            setMaxLevel(accessor, 5);
            // Replace vanilla's "no ammo used" with a per-level chance to keep the arrow
            clearEffects(accessor);
            accessor.indexed$invokeGetEffectsList(IndexedEnchantmentComponents.REPLENISH_PROJECTILE).add(new ConditionalEffect<>(
                    new AddValue(LevelBasedValue.perLevel(1F, 1F)), Optional.empty()));
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.KNOCKBACK.equals(key)) {
            setMaxLevel(accessor, 5);
            if (nerfs) {
                clearEffects(accessor);
                accessor.indexed$invokeGetEffectsList(EnchantmentEffectComponents.KNOCKBACK).add(new ConditionalEffect<>(
                        new AddValue(LevelBasedValue.perLevel(0.7F, 0.7F)), Optional.empty()));
            }
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.LOYALTY.equals(key)) {
            setWeightAndMaxLevel(accessor, 2, 5); // Rare
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.MENDING.equals(key)) {
            setMaxLevel(accessor, 5);
            clearEffects(accessor);
            accessor.indexed$invokeGetEffectsList(EnchantmentEffectComponents.REPAIR_WITH_XP).add(new ConditionalEffect<>(
                    new AddValue(LevelBasedValue.perLevel(2.0F, 2.0F)), Optional.empty()));
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.MULTISHOT.equals(key)) {
            setWeightAndMaxLevel(accessor, 1, 5); // Very Rare
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.PIERCING.equals(key)) {
            setWeightAndMaxLevel(accessor, 5, 5); // Uncommon
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.PROTECTION.equals(key)) {
            setMaxLevel(accessor, 5);
            if (nerfs) {
                clearEffects(accessor);
                accessor.indexed$invokeGetEffectsList(EnchantmentEffectComponents.DAMAGE_PROTECTION).add(new ConditionalEffect<>(
                        new AddValue(LevelBasedValue.perLevel(0.5F, 0.5F)),
                        Optional.of(Holder.direct(DamageSourceCondition.hasDamageSource(DamageSourcePredicate.Builder.damageType()
                                .tag(TagPredicate.isNot(registryLookup.lookup(Registries.DAMAGE_TYPE).orElseThrow(), DamageTypeTags.BYPASSES_INVULNERABILITY))).build()))));
            }
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.PUNCH.equals(key)) {
            setMaxLevel(accessor, 5);
            if (nerfs) {
                clearEffects(accessor);
                accessor.indexed$invokeGetEffectsList(EnchantmentEffectComponents.KNOCKBACK).add(new ConditionalEffect<>(
                        new AddValue(LevelBasedValue.perLevel(0.75F)),
                        Optional.of(Holder.direct(LootItemEntityPropertyCondition.hasProperties(
                                LootContext.EntityTarget.DIRECT_ATTACKER,
                                EntityPredicate.Builder.entity().of(registryLookup.lookup(Registries.ENTITY_TYPE).orElseThrow(), EntityTypeTags.ARROWS).build()
                        ).build()))));
            }
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.QUICK_CHARGE.equals(key)) {
            setWeightAndMaxLevel(accessor, 2, 5); // Rare
            if (nerfs) {
                clearEffects(accessor);
                accessor.indexed$getEffectMap().set(EnchantmentEffectComponents.CROSSBOW_CHARGE_TIME, new AddValue(LevelBasedValue.perLevel(-0.2F)));
                accessor.indexed$getEffectMap().set(EnchantmentEffectComponents.CROSSBOW_CHARGING_SOUNDS, List.of(
                        new CrossbowItem.ChargingSounds(Optional.of(SoundEvents.CROSSBOW_QUICK_CHARGE_1), Optional.empty(), Optional.of(SoundEvents.CROSSBOW_LOADING_END)),
                        new CrossbowItem.ChargingSounds(Optional.of(SoundEvents.CROSSBOW_QUICK_CHARGE_2), Optional.empty(), Optional.of(SoundEvents.CROSSBOW_LOADING_END)),
                        new CrossbowItem.ChargingSounds(Optional.of(SoundEvents.CROSSBOW_QUICK_CHARGE_3), Optional.empty(), Optional.of(SoundEvents.CROSSBOW_LOADING_END))));
            }
            clearExclusiveEnchantments(builder);
        } else if (Enchantments.SILK_TOUCH.equals(key)) {
            setWeightAndMaxLevel(accessor, 2, 1); // Rare, stays level I and keeps its Fortune exclusivity
            markModified(builder, accessor);
        } else if (Enchantments.FORTUNE.equals(key)) {
            setMaxLevel(accessor, 5); // keeps its Silk Touch exclusivity
            markModified(builder, accessor);
        } else if (Enchantments.SWIFT_SNEAK.equals(key)) {
            setMaxLevel(accessor, 5);
            if (nerfs) {
                clearEffects(accessor);
                accessor.indexed$invokeGetEffectsList(EnchantmentEffectComponents.ATTRIBUTES).add(new EnchantmentAttributeEffect(
                        Identifier.withDefaultNamespace("enchantment.swift_sneak"),
                        Attributes.SNEAKING_SPEED,
                        LevelBasedValue.perLevel(0.10F),
                        AttributeModifier.Operation.ADD_VALUE));
            }
            clearExclusiveEnchantments(builder);
        }
    }

    static void setMaxLevel(EnchantmentBuilderAccessor accessor, int maxLevel) {
        Enchantment.EnchantmentDefinition d = accessor.indexed$getDefinition();
        setWeightAndMaxLevel(accessor, d.weight(), maxLevel);
    }

    private static void setWeightAndMaxLevel(EnchantmentBuilderAccessor accessor, int weight, int maxLevel) {
        Enchantment.EnchantmentDefinition d = accessor.indexed$getDefinition();
        accessor.indexed$setDefinition(new Enchantment.EnchantmentDefinition(
                d.supportedItems(), d.primaryItems(), weight, maxLevel, d.minCost(), d.maxCost(), d.anvilCost(), d.slots()));
    }

    private static void clearEffects(EnchantmentBuilderAccessor accessor) {
        accessor.indexed$setEffectMap(DataComponentMap.builder());
        accessor.indexed$setEffectLists(new HashMap<>());
    }

    /**
     * Fabric only rebuilds the enchantment when a {@link Enchantment.Builder} method was called during the
     * event (its builder mixin sets a "modified" flag); writes through our accessor alone are discarded.
     * Re-applying the current exclusive set flags the builder without changing anything.
     * Every branch that doesn't already call a builder method must call this.
     */
    private static void markModified(Enchantment.Builder builder, EnchantmentBuilderAccessor accessor) {
        builder.exclusiveWith(accessor.indexed$getExclusiveSet());
    }

    private static void clearExclusiveEnchantments(Enchantment.Builder builder) {
        builder.exclusiveWith(HolderSet.direct());
    }
}
