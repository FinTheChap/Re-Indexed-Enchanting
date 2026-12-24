package com.astrazoey.indexed.loot;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Fishing;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/** Passes where {@link Fishing#biome} is the given one. */
public record FishingBiomeCheck(String biome) implements LootItemCondition {
    private static final LootItemConditionType TYPE = new LootItemConditionType(new Serializer<FishingBiomeCheck>() {
        @Override
        public void serialize(JsonObject json, FishingBiomeCheck check, JsonSerializationContext context) {
            json.addProperty("biome", check.biome);
        }

        @Override
        public FishingBiomeCheck deserialize(JsonObject json, JsonDeserializationContext context) {
            return new FishingBiomeCheck(GsonHelper.getAsString(json, "biome"));
        }
    });

    public static void init() {
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, CommonClass.id("fishing_biome"), TYPE);
    }

    @Override
    public LootItemConditionType getType() {
        return TYPE;
    }

    @Override
    public boolean test(LootContext context) {
        var origin = context.getParamOrNull(LootContextParams.ORIGIN);
        return origin != null && Fishing.biome(context.getLevel().getBiome(BlockPos.containing(origin))).equals(biome);
    }
}
