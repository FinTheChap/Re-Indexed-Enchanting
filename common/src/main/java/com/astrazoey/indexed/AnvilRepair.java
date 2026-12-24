package com.astrazoey.indexed;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

    public static void registerDispenserBehavior() {
        DispenserBlock.registerBehavior(Items.IRON_BLOCK, new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos target = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                BlockState state = source.getLevel().getBlockState(target);
                if (!MechanicSettings.get().anvil_block_repair || !(state.getBlock() instanceof AnvilBlock)) {
                    setSuccess(true);
                    return super.execute(source, stack); // vanilla: drop the item
                }
                setSuccess(repair(source.getLevel(), target));
                if (isSuccess()) {
                    stack.shrink(1);
                }
                return stack;
            }
        });
    }
}
