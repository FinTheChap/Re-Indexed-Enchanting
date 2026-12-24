package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.AnvilRepair;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

// Right-clicking a damaged anvil with an iron block repairs it by one stage
@Mixin(AnvilBlock.class)
public abstract class AnvilBlockMixin extends FallingBlock {

    protected AnvilBlockMixin(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!MechanicSettings.forSide(level.isClientSide()).anvil_block_repair || !stack.is(Items.IRON_BLOCK) || AnvilRepair.repaired(state) == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        if (!level.isClientSide()) {
            AnvilRepair.repair(level, pos);
            stack.consume(1, player);
        }
        return ItemInteractionResult.SUCCESS;
    }
}
