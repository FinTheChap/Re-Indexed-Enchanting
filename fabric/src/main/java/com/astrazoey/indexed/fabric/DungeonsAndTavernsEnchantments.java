package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Constants;
import com.astrazoey.indexed.compat.DungeonsAndTaverns;
import com.astrazoey.indexed.mixin.EnchantmentBuilderAccessor;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderGetter;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.Optional;
import com.google.gson.JsonPrimitive;
import net.minecraft.advancements.criterion.EntityPredicate;
import net.minecraft.advancements.criterion.NbtPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.LevelBasedValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Dungeons and Taverns compatibility: rescales D&T's (loot-only) enchantments to Indexed's I-V system.
 * <p>
 * D&T is optional and never referenced at compile time: its enchantments are matched by registry key, so nothing here
 * runs without it. Like the vanilla changes, max levels and exclusivity always change (while {@code enable_dnt_compat}
 * is on), and the per-level value rescales only apply while {@code enable_enchantment_nerfs} is on. Wither Coated IV-V
 * are new levels rather than a nerf, so they always apply.
 * <p>
 * Effect values are rewritten without rebuilding D&T's conditions: each effect component is encoded to JSON with its
 * own codec, the exact old {@link LevelBasedValue}s are swapped for the new ones, and the result is decoded back. Every
 * rewrite has an expected match count; if D&T's data ever differs from what this was written against, that enchantment
 * is left completely untouched and a warning is logged (nothing is half-applied).
 */
final class DungeonsAndTavernsEnchantments {

    private enum Exclusivity {
        /** Leave D&T's exclusive set as it is. */
        KEEP,
        /** Compatible with everything (Indexed's default). */
        CLEAR,
        /** Only exclusive with Ghasted (whose arrows-to-fireballs conversion would stop Gravity from ever triggering). */
        GHASTED_ONLY
    }

    /** One JSON rewrite across the enchantment's effect components, applied {@code expected} times in total. */
    private record Rewrite(String name, Function<JsonElement, Integer> apply, int expected) {
    }

    private record Plan(int maxLevel, Exclusivity exclusivity, List<Rewrite> nerfs, List<Rewrite> always) {
        Plan(int maxLevel, Exclusivity exclusivity, Rewrite... nerfs) {
            this(maxLevel, exclusivity, List.of(nerfs), List.of());
        }
    }

    /** {@code maxLevel} 0 = keep D&T's max level. Enchantments without a plan (Ghasted, Wax Wings, Conductivity) are untouched. */
    private static final Map<ResourceKey<Enchantment>, Plan> PLANS = new LinkedHashMap<>();

    static {
        // Outreach: reach +0.5/0.9/1.3/1.7/2.1 (was +0.5 per level up to IV = +2.0)
        PLANS.put(DungeonsAndTaverns.OUTREACH, new Plan(5, Exclusivity.KEEP,
                swap("reach", linear(0.5F, 0.5F), linear(0.5F, 0.4F), 1)));
        // Spiteful: damage +1.5..+6.5 (was +2 per level up to III = +6); Strength chance 25..65% (was 30/45/60%)
        PLANS.put(DungeonsAndTaverns.SPITEFUL, new Plan(5, Exclusivity.KEEP,
                swap("damage", linear(2F, 2F), linear(1.5F, 1.25F), 1),
                swap("strength chance", linear(0.3F, 0.15F), linear(0.25F, 0.1F), 1)));
        // Traveler: step .50..70 (was .5/.6/.7), speed +.009..021 (was +.010/.015/.020); compatible with Soul Speed
        PLANS.put(DungeonsAndTaverns.TRAVELER, new Plan(5, Exclusivity.CLEAR,
                swap("step height", linear(0.5F, 0.1F), linear(0.5F, 0.05F), 1),
                swap("speed", linear(0.01F, 0.005F), linear(0.009F, 0.003F), 1)));
        // Swift Soar: sprinting boost 20/27.5/35/42.5/50% (was 20/35/50%). D&T 5 has one function per level, so I-II, III-IV
        // and V run its three functions, and addSwiftSoarSteps fills the levels in between
        PLANS.put(DungeonsAndTaverns.SWIFT_SOAR, new Plan(5, Exclusivity.KEEP,
                swap("level I function", lookup(0F, 100F, 0F, 0F), lookup(0F, 100F, 100F, 0F, 0F, 0F), 1),
                swap("level II function", lookup(0F, 0F, 100F, 0F), lookup(0F, 0F, 0F, 100F, 100F, 0F), 1),
                swap("level III function", lookup(100F, 0F, 0F, 100F), lookup(100F, 0F, 0F, 0F, 0F, 100F), 1)));
        // Hydro Veil: V == old IV. Heal every 80/65/50/35/20 ticks, fire/explosion protection 4 per level;
        // the fire and explosion knockback immunity is the same at every level in D&T 5
        PLANS.put(DungeonsAndTaverns.HYDRO_VEIL, new Plan(5, Exclusivity.KEEP,
                swap("protection", linear(5F, 5F), linear(4F, 4F), 1),
                new Rewrite("heal interval", DungeonsAndTavernsEnchantments::hydroVeilHealIntervals, 1)));
        // Gravity: pull -0.75..-1.35 (was -0.75/-1.0/-1.25); only exclusive with Ghasted
        PLANS.put(DungeonsAndTaverns.GRAVITY, new Plan(5, Exclusivity.GHASTED_ONLY,
                swap("pull", linear(-0.75F, -0.25F), linear(-0.75F, -0.15F), 7)));
        // Blowthrough and Tri-Shot: D&T's formulas already match Indexed's Piercing V / Multishot V (1-5 pierces, 3-11 arrows)
        PLANS.put(DungeonsAndTaverns.BLOWTHROUGH, new Plan(5, Exclusivity.CLEAR));
        PLANS.put(DungeonsAndTaverns.TRI_SHOT, new Plan(5, Exclusivity.CLEAR));
        // Already level V: values kept (like Smite/Bane), exclusivity cleared
        PLANS.put(DungeonsAndTaverns.AERIALS_BANE, new Plan(0, Exclusivity.CLEAR));
        PLANS.put(DungeonsAndTaverns.ILLAGERS_BANE, new Plan(0, Exclusivity.CLEAR));
        PLANS.put(DungeonsAndTaverns.MIGHT, new Plan(0, Exclusivity.CLEAR));
        // Wither Coated: I-III unchanged (Wither I 20s / II 10s / III 5s), IV = Wither III 5.8s, V = Wither III 6.7s
        PLANS.put(DungeonsAndTaverns.WITHER_COATED, new Plan(5, Exclusivity.KEEP, List.of(), List.of(
                swap("wither duration", LevelBasedValue.lookup(List.of(20F, 10F, 5F), LevelBasedValue.constant(5F)),
                        LevelBasedValue.lookup(List.of(20F, 10F, 5F, 5.8F, 6.7F), LevelBasedValue.constant(6.7F)), 2))));
        // Antidote: stays level I, compatible with the Protection family
        PLANS.put(DungeonsAndTaverns.ANTIDOTE, new Plan(0, Exclusivity.CLEAR));
        // Photosynthesis: stays level I and exclusive with Mending; repairs at half speed (0.5% chance per tick, was 1%)
        PLANS.put(DungeonsAndTaverns.PHOTOSYNTHESIS, new Plan(0, Exclusivity.KEEP,
                swap("repair chance", LevelBasedValue.constant(0.01F), LevelBasedValue.constant(0.005F), 2)));
    }

    private DungeonsAndTavernsEnchantments() {
    }

    static void modify(ResourceKey<Enchantment> key, Enchantment.Builder builder, RegistryOps<JsonElement> registries) {
        Plan plan = PLANS.get(key);
        if (plan == null || !CommonClass.getConfig().isEnableDntCompat()) {
            return;
        }
        EnchantmentBuilderAccessor accessor = (EnchantmentBuilderAccessor) builder;
        List<Rewrite> rewrites = new ArrayList<>(plan.always());
        if (CommonClass.getConfig().isEnableEnchantmentNerfs()) {
            rewrites.addAll(plan.nerfs());
        }

        try {
            // Stage everything first so a mismatch leaves the enchantment exactly as D&T defined it
            Map<DataComponentType<?>, List<?>> staged = rewrites.isEmpty() ? Map.of()
                    : stageRewrites(accessor, encodable(registries), rewrites);
            HolderSet<Enchantment> exclusiveSet = switch (plan.exclusivity()) {
                case KEEP -> accessor.indexed$getExclusiveSet();
                case CLEAR -> HolderSet.direct();
                case GHASTED_ONLY -> {
                    HolderGetter<Enchantment> enchantments = registries.getter(Registries.ENCHANTMENT).orElseThrow();
                    // D&T's own single-entry tag, so a missing Ghasted can't leave an unbound reference behind
                    yield enchantments.getOrThrow(TagKey.create(Registries.ENCHANTMENT, DungeonsAndTaverns.id("ghasted")));
                }
            };

            staged.forEach((type, values) -> replaceList(accessor, type, values));
            if (plan.maxLevel() > 0) {
                IndexedEnchantmentModifications.setMaxLevel(accessor, plan.maxLevel());
            }
            if (key.equals(DungeonsAndTaverns.SWIFT_SOAR)) {
                addSwiftSoarSteps(builder, CommonClass.getConfig().isEnableEnchantmentNerfs());
            }
            // A Builder call is also what makes Fabric keep the changes (see IndexedEnchantmentModifications#markModified)
            builder.exclusiveWith(exclusiveSet);
        } catch (RuntimeException e) {
            Constants.LOG.warn("Dungeons and Taverns compat: {} doesn't match the expected data ({}); leaving it unchanged", key.identifier(), e.getMessage());
        }
    }

    /** The speed D&T's functions don't have, on top of theirs: II and IV with the nerfs, IV and V (65/80%) without. */
    private static void addSwiftSoarSteps(Enchantment.Builder builder, boolean nerfs) {
        CompoundTag sprinting = new CompoundTag();
        ListTag tags = new ListTag();
        tags.add(StringTag.valueOf("sprinting")); // set by D&T's functions
        sprinting.put("Tags", tags);
        builder.withEffect(EnchantmentEffectComponents.LOCATION_CHANGED,
                new EnchantmentAttributeEffect(CommonClass.id("swift_soar_step"), Attributes.FLYING_SPEED,
                        nerfs ? lookup(0F, 0F, 0.075F, 0F, 0.075F, 0F) : lookup(0.3F, 0F, 0F, 0F, 0.15F, 0.3F), AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS, EntityPredicate.Builder.entity().nbt(new NbtPredicate(sprinting))));
    }

    // ---------------------------------------------------------------- effect rewriting

    /** While enchantments load, built-in registries are wrapped, and their holders refuse to be written for the wrapper. */
    private static RegistryOps<JsonElement> encodable(RegistryOps<JsonElement> loading) {
        return RegistryOps.create(JsonOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> Optional<RegistryOps.RegistryInfo<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                Optional<HolderOwner<T>> builtIn = BuiltInRegistries.REGISTRY.getOptional(key.identifier()).map(registry -> (HolderOwner<T>) registry);
                return loading.<T>getter(key).flatMap(getter -> builtIn.or(() -> loading.owner(key))
                        .map(owner -> new RegistryOps.RegistryInfo<>(owner, getter, Lifecycle.stable())));
            }
        });
    }

    private static Map<DataComponentType<?>, List<?>> stageRewrites(EnchantmentBuilderAccessor accessor, RegistryOps<JsonElement> ops, List<Rewrite> rewrites) {
        Map<DataComponentType<?>, JsonElement> encoded = new LinkedHashMap<>();
        for (DataComponentType<?> type : List.copyOf(accessor.indexed$getEffectLists().keySet())) {
            encoded.put(type, encode(accessor, type, ops));
        }
        Map<DataComponentType<?>, Integer> touched = new LinkedHashMap<>();
        for (Rewrite rewrite : rewrites) {
            int total = 0;
            for (Map.Entry<DataComponentType<?>, JsonElement> entry : encoded.entrySet()) {
                int count = rewrite.apply().apply(entry.getValue());
                if (count > 0) {
                    touched.merge(entry.getKey(), count, Integer::sum);
                }
                total += count;
            }
            if (total != rewrite.expected()) {
                throw new IllegalStateException(rewrite.name() + ": expected " + rewrite.expected() + " match(es), found " + total);
            }
        }
        Map<DataComponentType<?>, List<?>> staged = new LinkedHashMap<>();
        for (DataComponentType<?> type : touched.keySet()) {
            staged.put(type, decode(type, ops, encoded.get(type)));
        }
        return staged;
    }

    @SuppressWarnings("unchecked")
    private static <T> JsonElement encode(EnchantmentBuilderAccessor accessor, DataComponentType<?> rawType, RegistryOps<JsonElement> ops) {
        DataComponentType<List<T>> type = (DataComponentType<List<T>>) rawType;
        Codec<List<T>> codec = type.codecOrThrow();
        List<T> values = List.copyOf(accessor.indexed$invokeGetEffectsList(type));
        return codec.encodeStart(ops, values).getOrThrow(message -> new IllegalStateException("can't encode " + rawType + ": " + message));
    }

    @SuppressWarnings("unchecked")
    private static <T> List<T> decode(DataComponentType<?> rawType, RegistryOps<JsonElement> ops, JsonElement json) {
        Codec<List<T>> codec = ((DataComponentType<List<T>>) rawType).codecOrThrow();
        return codec.parse(ops, json).getOrThrow(message -> new IllegalStateException("can't decode " + rawType + ": " + message));
    }

    @SuppressWarnings("unchecked")
    private static <T> void replaceList(EnchantmentBuilderAccessor accessor, DataComponentType<?> rawType, List<?> values) {
        // The builder's list instance is the one held by its effect map, so it's replaced in place
        List<T> list = accessor.indexed$invokeGetEffectsList((DataComponentType<List<T>>) rawType);
        list.clear();
        list.addAll((List<T>) values);
    }

    private static LevelBasedValue lookup(float above, Float... byLevel) {
        return LevelBasedValue.lookup(List.of(byLevel), LevelBasedValue.constant(above));
    }

    private static LevelBasedValue linear(float base, float perLevelAboveFirst) {
        return LevelBasedValue.perLevel(base, perLevelAboveFirst);
    }

    private static JsonElement toJson(LevelBasedValue value) {
        return LevelBasedValue.CODEC.encodeStart(JsonOps.INSTANCE, value).getOrThrow();
    }

    /** Replaces every JSON node equal to {@code from} (encoded with the same codec, so the forms match) with {@code to}. */
    private static Rewrite swap(String name, LevelBasedValue from, LevelBasedValue to, int expected) {
        JsonElement fromJson = toJson(from);
        JsonElement toJson = toJson(to);
        return new Rewrite(name, root -> replaceAll(root, fromJson, toJson), expected);
    }

    private static int replaceAll(JsonElement node, JsonElement from, JsonElement to) {
        int count = 0;
        if (node instanceof JsonObject object) {
            for (String key : List.copyOf(object.keySet())) {
                JsonElement child = object.get(key);
                if (child.equals(from)) {
                    object.add(key, to.deepCopy());
                    count++;
                } else {
                    count += replaceAll(child, from, to);
                }
            }
        } else if (node instanceof JsonArray array) {
            for (int i = 0; i < array.size(); i++) {
                JsonElement child = array.get(i);
                if (child.equals(from)) {
                    array.set(i, to.deepCopy());
                    count++;
                } else {
                    count += replaceAll(child, from, to);
                }
            }
        }
        return count;
    }

    // ---------------------------------------------------------------- Hydro Veil heal intervals

    private static final int[] HYDRO_VEIL_OLD_INTERVALS = {80, 60, 40, 20};
    private static final int[] HYDRO_VEIL_NEW_INTERVALS = {80, 65, 50, 35, 20};

    /**
     * D&T picks the heal interval with four sibling condition branches, one per level: each holds a one-hot
     * {@code lookup} chance (100% at its level) and a {@code periodic_tick}. They are re-timed for I-IV and a
     * fifth branch is added for V (which also takes over the fallback for levels above V).
     * Returns 1 when the branch group was found and rewritten, 0 when this component doesn't have it.
     */
    private static int hydroVeilHealIntervals(JsonElement root) {
        JsonArray branches = findHealBranches(root);
        if (branches == null) {
            return 0;
        }
        JsonElement[] byLevel = new JsonElement[4];
        for (JsonElement branch : branches) {
            JsonObject lookup = findOneHotLookups(branch).getFirst();
            int level = oneHotIndex(lookup.getAsJsonArray("values"));
            if (level < 0 || byLevel[level] != null) {
                throw new IllegalStateException("heal interval: unexpected lookup " + lookup);
            }
            byLevel[level] = branch;
        }
        JsonArray rebuilt = new JsonArray();
        for (int level = 0; level < 5; level++) {
            JsonElement branch = byLevel[Math.min(level, 3)].deepCopy();
            JsonObject lookup = findOneHotLookups(branch).getFirst();
            JsonArray values = new JsonArray();
            for (int i = 0; i < 5; i++) {
                values.add(i == level ? 100.0F : 0.0F);
            }
            lookup.add("values", values);
            lookup.add("fallback", new JsonPrimitive(level == 4 ? 100.0F : 0.0F));
            int oldInterval = HYDRO_VEIL_OLD_INTERVALS[Math.min(level, 3)];
            if (setPeriodicTick(branch, oldInterval, HYDRO_VEIL_NEW_INTERVALS[level]) != 1) {
                throw new IllegalStateException("heal interval: no periodic_tick " + oldInterval + " in branch " + (level + 1));
            }
            rebuilt.add(branch);
        }
        branches.asList().clear();
        branches.addAll(rebuilt);
        return 1;
    }

    /** The array holding exactly four branches that each contain exactly one 4-value one-hot lookup. */
    private static JsonArray findHealBranches(JsonElement node) {
        if (node instanceof JsonArray array) {
            if (array.size() == 4 && array.asList().stream().allMatch(e -> findOneHotLookups(e).size() == 1)) {
                return array;
            }
            for (JsonElement child : array) {
                JsonArray found = findHealBranches(child);
                if (found != null) {
                    return found;
                }
            }
        } else if (node instanceof JsonObject object) {
            for (JsonElement child : object.asMap().values()) {
                JsonArray found = findHealBranches(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static List<JsonObject> findOneHotLookups(JsonElement node) {
        List<JsonObject> found = new ArrayList<>();
        collectOneHotLookups(node, found);
        return found;
    }

    private static void collectOneHotLookups(JsonElement node, List<JsonObject> found) {
        if (node instanceof JsonObject object) {
            JsonElement type = object.get("type");
            if (type != null && type.isJsonPrimitive() && type.getAsString().endsWith("lookup")
                    && object.get("values") instanceof JsonArray values && values.size() == 4 && oneHotIndex(values) >= 0) {
                found.add(object);
                return;
            }
            object.asMap().values().forEach(child -> collectOneHotLookups(child, found));
        } else if (node instanceof JsonArray array) {
            array.forEach(child -> collectOneHotLookups(child, found));
        }
    }

    private static int oneHotIndex(JsonArray values) {
        int index = -1;
        for (int i = 0; i < values.size(); i++) {
            float value = values.get(i).getAsFloat();
            if (value == 100.0F) {
                if (index >= 0) {
                    return -1;
                }
                index = i;
            } else if (value != 0.0F) {
                return -1;
            }
        }
        return index;
    }

    private static int setPeriodicTick(JsonElement node, int from, int to) {
        int count = 0;
        if (node instanceof JsonObject object) {
            for (String key : List.copyOf(object.keySet())) {
                JsonElement child = object.get(key);
                if (key.endsWith("periodic_tick") && child.isJsonPrimitive() && child.getAsInt() == from) {
                    object.add(key, new JsonPrimitive(to));
                    count++;
                } else {
                    count += setPeriodicTick(child, from, to);
                }
            }
        } else if (node instanceof JsonArray array) {
            for (JsonElement child : array) {
                count += setPeriodicTick(child, from, to);
            }
        }
        return count;
    }
}
