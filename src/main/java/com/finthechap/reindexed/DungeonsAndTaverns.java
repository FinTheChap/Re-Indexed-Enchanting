package com.finthechap.reindexed;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry;
import io.papermc.paper.registry.set.RegistrySet;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Makes the enchantments of the Dungeons and Taverns datapack fit ours: up to level V, weaker per level, and with fewer conflicts. */
final class DungeonsAndTaverns {
    static final String NAMESPACE = "nova_structures";

    private enum Conflicts { KEEP, NONE, GHASTED }

    /** Replaces a value in the effects, which must be there exactly this many times. */
    record Swap(JsonElement from, JsonElement to, int times) {
    }

    /** Level 0 keeps the highest level. The balanced values depend on the balance setting. */
    private record Plan(int maxLevel, Conflicts conflicts, List<Swap> always, List<Swap> balanced) {
        Plan(int maxLevel, Conflicts conflicts, Swap... balanced) {
            this(maxLevel, conflicts, List.of(), List.of(balanced));
        }
    }

    /** The same numbers as in the mod. Ghasted, Wax Wings and Conductivity stay as they are. */
    private static final Map<String, Plan> PLANS = Map.ofEntries(
            Map.entry("outreach", new Plan(5, Conflicts.KEEP, swap(levels(0.5F, 0.5F), levels(0.5F, 0.4F)))),
            Map.entry("spiteful", new Plan(5, Conflicts.KEEP, swap(levels(2, 2), levels(1.5F, 1.25F)), swap(levels(0.3F, 0.15F), levels(0.25F, 0.1F)))),
            Map.entry("traveler", new Plan(5, Conflicts.NONE, swap(levels(0.5F, 0.1F), levels(0.5F, 0.05F)), swap(levels(0.01F, 0.005F), levels(0.009F, 0.003F)))),
            Map.entry("swift_soar", new Plan(5, Conflicts.KEEP,
                    swap(levels(0.33333334F, 0.33333334F), levels(0.2F, 0.2F)), swap(levels(0.1F, 0.05F), levels(0.09F, 0.03F)),
                    swap(lookup(3, 1, 2, 3), levels(0.6F, 0.6F)), swap(levels(0.1F, 0.1F), levels(0.08F, 0.06F)))),
            Map.entry("hydro_veil", new Plan(5, Conflicts.KEEP,
                    swap(levels(-0.25F, -0.25F), levels(-0.2F, -0.2F)), swap(levels(0.25F, 0.25F), levels(0.2F, 0.2F)), swap(levels(5, 5), levels(4, 4)),
                    swap(heals(1, 4, 80), heals(1, 5, 80)), swap(heals(2, 4, 60), heals(2, 5, 65)), swap(heals(3, 4, 40), heals(3, 5, 50)),
                    swap(heals(4, 4, 20), terms("any_of", heals(4, 5, 35), heals(5, 5, 20))))),
            Map.entry("gravity", new Plan(5, Conflicts.GHASTED, new Swap(levels(-0.75F, -0.25F), levels(-0.75F, -0.15F), 7))),
            Map.entry("piercing", new Plan(5, Conflicts.NONE)),
            Map.entry("multishot", new Plan(5, Conflicts.NONE)),
            Map.entry("aerials_bane", new Plan(0, Conflicts.NONE)),
            Map.entry("illagers_bane", new Plan(0, Conflicts.NONE)),
            Map.entry("power", new Plan(0, Conflicts.NONE)),
            Map.entry("antidote", new Plan(0, Conflicts.NONE)),
            Map.entry("wither_coated", new Plan(5, Conflicts.KEEP, List.of(new Swap(lookup(3, 12, 6, 3), lookup(4, 12, 6, 3, 3.5F, 4), 2)), List.of())),
            Map.entry("photosynthesis", new Plan(0, Conflicts.KEEP, new Swap(new JsonPrimitive(0.01F), new JsonPrimitive(0.005F), 2))));

    private DungeonsAndTaverns() {
    }

    /** These only come from their own loot: the table never picks them, and a copied book always wears out. */
    static boolean owns(Enchantment enchantment) {
        return enchantment.getKey().getNamespace().equals(NAMESPACE);
    }

    /** Throws an exception without changing anything if the enchantment isn't what we expect, for example in a newer version. */
    static void change(String name, EnchantmentRegistryEntry.Builder builder, boolean balanced) throws ReflectiveOperationException {
        Plan plan = PLANS.get(name);
        if (plan == null) {
            return;
        }
        List<Swap> swaps = new ArrayList<>(plan.always);
        if (balanced) {
            swaps.addAll(plan.balanced);
        }
        if (!swaps.isEmpty()) {
            changeEffects(builder, swaps);
        }
        if (plan.maxLevel > 0) {
            builder.maxLevel(plan.maxLevel);
        }
        if (plan.conflicts == Conflicts.NONE) {
            builder.exclusiveWith(RegistrySet.keySet(RegistryKey.ENCHANTMENT));
        } else if (plan.conflicts == Conflicts.GHASTED) { // its fireballs would stop Gravity from working
            builder.exclusiveWith(RegistrySet.keySet(RegistryKey.ENCHANTMENT, TypedKey.create(RegistryKey.ENCHANTMENT, Key.key(NAMESPACE, "ghasted"))));
        }
    }

    /** Paper can't change effects, so this uses Minecraft's own code to turn them into JSON and back. */
    private static void changeEffects(Object builder, List<Swap> swaps) throws ReflectiveOperationException {
        Object lookup = field(builder, "conversions").get(builder);
        lookup = lookup.getClass().getMethod("lookup").invoke(lookup);
        Object jsonOps = Class.forName("com.mojang.serialization.JsonOps").getField("INSTANCE").get(null);
        Object ops = null;
        for (Method method : Class.forName("net.minecraft.resources.RegistryOps").getMethods()) {
            if (method.getName().equals("create") && method.getParameterCount() == 2 && method.getParameterTypes()[1].isInstance(lookup)) {
                ops = method.invoke(null, jsonOps, lookup);
            }
        }
        Object codec = Class.forName("net.minecraft.world.item.enchantment.EnchantmentEffectComponents").getField("CODEC").get(null);
        Class<?> dynamicOps = Class.forName("com.mojang.serialization.DynamicOps");
        Field effects = field(builder, "effects");
        JsonElement json = (JsonElement) result(Class.forName("com.mojang.serialization.Encoder")
                .getMethod("encodeStart", dynamicOps, Object.class).invoke(codec, ops, effects.get(builder)));
        effects.set(builder, result(Class.forName("com.mojang.serialization.Decoder")
                .getMethod("parse", dynamicOps, Object.class).invoke(codec, ops, swapAll(json, swaps))));
    }

    private static Field field(Object object, String name) throws NoSuchFieldException {
        for (Class<?> type = object.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getName().equals(name)) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object result(Object dataResult) throws ReflectiveOperationException {
        return Class.forName("com.mojang.serialization.DataResult").getMethod("getOrThrow").invoke(dataResult);
    }

    static JsonElement swapAll(JsonElement json, List<Swap> swaps) {
        for (Swap swap : swaps) {
            int found = replace(json, swap);
            if (found != swap.times) {
                throw new IllegalStateException("expected " + swap.from + " " + swap.times + " times, found " + found);
            }
        }
        return json;
    }

    private static int replace(JsonElement json, Swap swap) {
        int found = 0;
        if (json instanceof JsonObject object) {
            for (var entry : object.entrySet()) {
                if (entry.getValue().equals(swap.from)) {
                    entry.setValue(swap.to.deepCopy());
                    found++;
                } else {
                    found += replace(entry.getValue(), swap);
                }
            }
        } else if (json instanceof JsonArray array) {
            for (int i = 0; i < array.size(); i++) {
                if (array.get(i).equals(swap.from)) {
                    array.set(i, swap.to.deepCopy());
                    found++;
                } else {
                    found += replace(array.get(i), swap);
                }
            }
        }
        return found;
    }

    private static Swap swap(JsonElement from, JsonElement to) {
        return new Swap(from, to, 1);
    }

    private static JsonObject object(String type) {
        JsonObject object = new JsonObject();
        object.addProperty("type", "minecraft:" + type);
        return object;
    }

    static JsonObject levels(float base, float perLevel) {
        JsonObject object = object("linear");
        object.addProperty("base", base);
        object.addProperty("per_level_above_first", perLevel);
        return object;
    }

    private static JsonObject lookup(float fallback, float... values) {
        JsonObject object = object("lookup");
        JsonArray array = new JsonArray();
        for (float value : values) {
            array.add(value);
        }
        object.add("values", array);
        object.addProperty("fallback", fallback);
        return object;
    }

    private static JsonObject terms(String type, JsonObject... terms) {
        JsonObject object = object(type);
        JsonArray array = new JsonArray();
        for (JsonObject term : terms) {
            array.add(term);
        }
        object.add("terms", array);
        return object;
    }

    /** Hydro Veil's condition for one level: always, but only every few ticks. The highest level is also used for those above it. */
    private static JsonObject heals(int level, int maxLevel, int ticks) {
        float[] values = new float[maxLevel];
        values[level - 1] = 100;
        JsonObject amount = object("enchantment_level");
        amount.add("amount", lookup(level == maxLevel ? 100 : 0, values));
        JsonObject chance = object("random_chance");
        chance.add("chance", amount);
        JsonObject predicate = new JsonObject();
        predicate.addProperty("minecraft:periodic_tick", ticks);
        JsonObject entity = object("entity_properties");
        entity.addProperty("entity", "this");
        entity.add("predicate", predicate);
        return terms("all_of", chance, entity);
    }
}
