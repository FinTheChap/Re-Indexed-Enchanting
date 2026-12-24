package com.astrazoey.indexed.fabric.client.mixin;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.fabric.client.ClientEnchantingPreview;
import net.minecraft.client.gui.components.inventory.EnchantmentOptionButton;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Slot-based icons on the enchanting table's buttons. */
@Mixin(EnchantmentOptionButton.class)
public abstract class EnchantmentOptionButtonMixin {

    @Shadow @Final private EnchantmentMenu menu;
    @Shadow @Final private int index;

    @ModifyArg(method = "extractContents", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private Identifier indexed$slotIcon(Identifier sprite) {
        if (!MechanicSettings.forSide(true).new_enchanting_table || !sprite.getPath().startsWith("container/enchanting_table/level_")) {
            return sprite;
        }
        String icon = ClientEnchantingPreview.icon(ClientEnchantingPreview.get(this.menu.containerId, this.index));
        return CommonClass.id("container/enchanting_table/" + icon + (sprite.getPath().endsWith("_disabled") ? "_disabled" : ""));
    }
}
