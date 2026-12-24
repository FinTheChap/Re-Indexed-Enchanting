package com.astrazoey.indexed.fabric.client.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.fabric.client.ClientEnchantingPreview;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The real price and a full preview of the result. */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {

    private EnchantmentScreenMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Unique
    private int indexed$price(int button) {
        return MechanicSettings.forSide(true).new_enchanting_table ? Math.ceilDiv(this.menu.costs[button], 10) : button + 1;
    }

    // Vanilla needs "i + 1" lapis: replace the 1 so the sum is the real price
    @ModifyConstant(method = "tickTooltipAndActiveState", constant = @Constant(intValue = 1, ordinal = 0))
    private int indexed$neededLapis(int one, @Local(name = "i") int button) {
        return indexed$price(button) - button;
    }

    @ModifyVariable(method = "getTooltip", at = @At("STORE"), name = "lapisCost")
    private int indexed$tooltipPrice(int vanilla) {
        return indexed$price(vanilla - 1);
    }

    /** The full result instead of vanilla's single clue, for the tooltip and the narrator. */
    @ModifyReturnValue(method = "getClue", at = @At("RETURN"))
    private Component indexed$fullPreview(Component clue, int button) {
        ItemStack result = ClientEnchantingPreview.get(this.menu.containerId, button);
        return clue == null || result.isEmpty() ? clue : CommonComponents.joinLines(ClientEnchantingPreview.describe(result));
    }
}
