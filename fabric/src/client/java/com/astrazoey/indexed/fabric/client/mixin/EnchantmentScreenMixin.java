package com.astrazoey.indexed.fabric.client.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.fabric.client.ClientEnchantingPreview;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
        return MechanicSettings.forSide(true).new_enchanting_table ? Math.ceilDiv(this.menu.costs[button], 10) : button + 1;
    }

    @ModifyArg(method = "extractBackground", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private Identifier indexed$slotIcon(Identifier sprite, @Local(name = "i") int button) {
        if (!MechanicSettings.forSide(true).new_enchanting_table || !sprite.getPath().startsWith("container/enchanting_table/level_")) {
            return sprite;
        }
        String icon = ClientEnchantingPreview.icon(ClientEnchantingPreview.get(this.menu.containerId, button));
        return CommonClass.id("container/enchanting_table/" + icon + (sprite.getPath().endsWith("_disabled") ? "_disabled" : ""));
    }

    // Vanilla needs "i + 1" lapis: replace the 1 so the sum is the real price
    @ModifyConstant(method = "extractBackground", constant = @Constant(intValue = 1, ordinal = 0))
    private int indexed$neededLapis(int one, @Local(name = "i") int button) {
        return indexed$price(button) - button;
    }

    @ModifyVariable(method = "extractRenderState", at = @At("STORE"), name = "cost")
    private int indexed$tooltipPrice(int vanilla) {
        return indexed$price(vanilla - 1);
    }

    @ModifyArg(method = "extractRenderState", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setComponentTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V"))
    private List<Component> indexed$fullPreview(List<Component> texts, @Local(name = "i") int button) {
        return ClientEnchantingPreview.tooltip(ClientEnchantingPreview.get(this.menu.containerId, button), texts);
    }
}
