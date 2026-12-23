package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.structures.SwampHutPiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Newly generated swamp huts get a chest next to the crafting table. */
@Mixin(SwampHutPiece.class)
public abstract class SwampHutChestMixin extends StructurePiece {

    private SwampHutChestMixin(StructurePieceType type, int genDepth, BoundingBox box) {
        super(type, genDepth, box);
    }

    @Inject(method = "postProcess", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/structures/SwampHutPiece;spawnCat(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;)V"))
    private void indexed$addChest(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
                                  BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos, CallbackInfo ci) {
        if (!MechanicSettings.get().swamp_hut_chest) {
            return;
        }
        this.createChest(level, chunkBB, random, 2, 2, 6, CommonClass.SWAMP_HUT_CHEST);
    }
}
