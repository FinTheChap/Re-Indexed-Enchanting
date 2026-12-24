package com.astrazoey.indexed.fabric.client.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Enchants;
import com.astrazoey.indexed.fabric.client.ClientEnchantingPreview;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Slot-based button icons, the real price and a full preview of the result. */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {

    private EnchantmentScreenMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Unique
    private int indexed$price(int button) {
        return MechanicSettings.forSide(true).new_enchanting_table ? Enchants.ceilDiv(this.menu.costs[button], 10) : button + 1;
    }

    /** The level icons are the only 16 pixel wide parts: column = button, row 239 = disabled. */
    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private void indexed$slotIcon(GuiGraphics graphics, ResourceLocation texture, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (width != 16 || !MechanicSettings.forSide(true).new_enchanting_table) {
            original.call(graphics, texture, x, y, u, v, width, height);
            return;
        }
        String icon = ClientEnchantingPreview.icon(ClientEnchantingPreview.get(this.menu.containerId, u / 16));
        graphics.blit(CommonClass.id("textures/gui/enchanting_table/" + icon + (v == 239 ? "_disabled" : "") + ".png"), x, y, 0, 0, 16, 16, 16, 16);
    }

    // Vanilla needs "i + 1" lapis: replace the 1 so the sum is the real price
    @ModifyConstant(method = "renderBg", constant = @Constant(intValue = 1, ordinal = 0))
    private int indexed$neededLapis(int one, @Local(index = 8) int button) {
        return indexed$price(button) - button;
    }

    @ModifyVariable(method = "render", at = @At("STORE"), index = 11)
    private int indexed$tooltipPrice(int vanilla) {
        return indexed$price(vanilla - 1);
    }

    @ModifyArg(method = "render", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V"))
    private List<Component> indexed$fullPreview(List<Component> texts, @Local(index = 7) int button) {
        return ClientEnchantingPreview.tooltip(ClientEnchantingPreview.get(this.menu.containerId, button), texts);
    }
}
