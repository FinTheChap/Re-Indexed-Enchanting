package com.astrazoey.indexed;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Repairs placed anvils with iron blocks, one damage stage at a time. */
public final class AnvilRepair {

    private AnvilRepair() {
    }

    /** The next better anvil stage, or null if {@code state} isn't a damaged anvil. */
    public static BlockState repaired(BlockState state) {
        Block better = state.is(Blocks.DAMAGED_ANVIL) ? Blocks.CHIPPED_ANVIL : state.is(Blocks.CHIPPED_ANVIL) ? Blocks.ANVIL : null;
        return better == null ? null : better.defaultBlockState().setValue(AnvilBlock.FACING, state.getValue(AnvilBlock.FACING));
    }

    public static boolean repair(Level level, BlockPos pos) {
        BlockState repaired = repaired(level.getBlockState(pos));
        if (repaired == null) {
            return false;
        }
        level.setBlock(pos, repaired, Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    /** Tried before an iron block's normal dispenser behaviour. Steps aside unless the dispenser faces an anvil. */
    public static final class DispenserRepair implements DispenseBehavior {
        public static final DispenserRepair INSTANCE = new DispenserRepair();
        // Never saved: DispenserBlockMixin adds it in code
        private static final MapCodec<DispenserRepair> CODEC = MapCodec.unit(INSTANCE);

        private DispenserRepair() {
        }

        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            BlockPos target = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
            if (!MechanicSettings.get().anvil_block_repair || !(source.level().getBlockState(target).getBlock() instanceof AnvilBlock)) {
                return DispenseResult.failure();
            }
            if (!repair(source.level(), target)) {
                return DispenseResult.stoppingFailure(); // undamaged anvil: keep the iron block
            }
            stack.shrink(1);
            return DispenseResult.success(stack);
        }

        @Override
        public MapCodec<DispenserRepair> codec() {
            return CODEC;
        }
    }
}
