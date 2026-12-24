package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.AnvilRepair;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Right-clicking a damaged anvil with an iron block repairs it by one stage
@Mixin(AnvilBlock.class)
public abstract class AnvilBlockMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void repairAnvil(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (!MechanicSettings.forSide(level.isClientSide()).anvil_block_repair || !stack.is(Items.IRON_BLOCK) || AnvilRepair.repaired(state) == null) {
            return;
        }
        if (!level.isClientSide()) {
            AnvilRepair.repair(level, pos);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        cir.setReturnValue(InteractionResult.SUCCESS);
    }
}
