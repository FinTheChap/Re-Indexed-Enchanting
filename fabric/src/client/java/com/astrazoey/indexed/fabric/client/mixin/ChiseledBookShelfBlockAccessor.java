package com.astrazoey.indexed.fabric.client.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Optional;

@Mixin(ChiseledBookShelfBlock.class)
public interface ChiseledBookShelfBlockAccessor {
    @Invoker("getRelativeHitCoordinatesForBlockFace")
    static Optional<Vec2> indexed$getRelativeHit(BlockHitResult hit, Direction facing) {
        throw new AssertionError();
    }

    @Invoker("getHitSlot")
    static int indexed$getHitSlot(Vec2 position) {
        throw new AssertionError();
    }
}
