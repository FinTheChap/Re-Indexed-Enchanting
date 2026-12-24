package com.astrazoey.indexed.loot;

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
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/** Passes where {@link Fishing#biome} is the given one. */
public record FishingBiomeCheck(String biome) implements LootItemCondition {

    public static final MapCodec<FishingBiomeCheck> CODEC = Codec.STRING.fieldOf("biome").xmap(FishingBiomeCheck::new, FishingBiomeCheck::biome);

    private static final LootItemConditionType TYPE = new LootItemConditionType(CODEC);

    public static void init() {
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, CommonClass.id("fishing_biome"), TYPE);
    }

    @Override
    public LootItemConditionType getType() {
        return TYPE;
    }

    @Override
    public boolean test(LootContext context) {
        var origin = context.getOptionalParameter(LootContextParams.ORIGIN);
        return origin != null && Fishing.biome(context.getLevel().getBiome(BlockPos.containing(origin))).equals(biome);
    }
}
