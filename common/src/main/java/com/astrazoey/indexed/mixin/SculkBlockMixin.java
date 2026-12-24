package com.astrazoey.indexed.mixin;

import net.minecraft.world.entity.Entity;
import com.astrazoey.indexed.MechanicSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SculkBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Natural sculk always drops its XP, even with Silk Touch. Sculk placed by a player never does, so it can't be
 * farmed. A block state remembers this, as it moves along with pistons; sculk from older worlds counts as natural.
 */
@Mixin(SculkBlock.class)
public abstract class SculkBlockMixin extends DropExperienceBlock {

    @Unique
    private static final BooleanProperty indexed$PLACED = BooleanProperty.create("placed");

    private SculkBlockMixin(IntProvider xpRange, Properties properties) {
        super(xpRange, properties);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void indexed$naturalByDefault(Properties properties, CallbackInfo ci) {
        this.registerDefaultState(this.defaultBlockState().setValue(indexed$PLACED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(indexed$PLACED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(indexed$PLACED, true);
    }

    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience, Entity breaker) {
        if (!MechanicSettings.get().natural_sculk_xp) {
            super.spawnAfterBreak(state, level, pos, tool, dropExperience, breaker);
        } else if (dropExperience && !state.getValue(indexed$PLACED)) {
            this.popExperience(level, pos, Math.max(1, EnchantmentHelper.processBlockExperience(level, tool, 1)));
        }
    }
}
