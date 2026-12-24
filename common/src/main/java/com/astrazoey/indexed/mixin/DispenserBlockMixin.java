package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.AnvilRepair;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(DispenserBlock.class)
public class DispenserBlockMixin {

    @ModifyReturnValue(method = "getDispenseMethods", at = @At("RETURN"))
    private List<DispenseBehavior> indexed$repairAnvils(List<DispenseBehavior> original, ServerLevel level, ItemStack stack) {
        if (!stack.is(Items.IRON_BLOCK)) {
            return original;
        }
        List<DispenseBehavior> behaviors = new ArrayList<>(original);
        behaviors.addFirst(AnvilRepair.DispenserRepair.INSTANCE);
        return behaviors;
    }
}
