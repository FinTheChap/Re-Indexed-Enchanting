package com.astrazoey.indexed.loot;

import net.minecraft.world.level.storage.loot.ValidationContext;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Fishing;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Passes where {@link Fishing#biome} is the given one. */
public record FishingBiomeCheck(String biome) implements LootItemCondition {

    public static final MapCodec<FishingBiomeCheck> CODEC = Codec.STRING.fieldOf("biome").xmap(FishingBiomeCheck::new, FishingBiomeCheck::biome);

    public static void init() {
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, CommonClass.id("fishing_biome"), CODEC);
    }

    @Override
    public Boolean constantValue(ConstantConditionEvaluationContext context) {
        return null; // depends on where the bobber is
    }

    @Override
    public void validate(ValidationContext context) {
        // nothing to check
    }

    @Override
    public MapCodec<FishingBiomeCheck> codec() {
        return CODEC;
    }

    @Override
    public boolean test(LootContext context) {
        var origin = context.getOptional(LootContextParams.ORIGIN);
        return origin != null && Fishing.biome(context.getLevel().getBiome(BlockPos.containing(origin))).equals(biome);
    }
}
