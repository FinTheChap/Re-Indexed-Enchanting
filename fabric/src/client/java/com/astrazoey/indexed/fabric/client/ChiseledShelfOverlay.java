package com.astrazoey.indexed.fabric.client;

import com.astrazoey.indexed.MechanicSettings;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** Shows the book you're looking at in a chiseled bookshelf, below the crosshair. */
public class ChiseledShelfOverlay implements HudElement {

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack book = lookedAtBook(minecraft);
        if (!MechanicSettings.get().shelf_overlay || book.isEmpty()) {
            return;
        }
        int x = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() / 2 + 12;
        graphics.item(book, x - 8, y);
        y += 20;
        List<Component> lines = ClientEnchantingPreview.describe(book);
        for (Component line : lines) {
            int width = minecraft.font.width(line);
            graphics.textWithBackdrop(minecraft.font, line, x - width / 2, y, width, 0xFFFFFFFF);
            y += 11;
        }
    }

    private static ItemStack lookedAtBook(Minecraft minecraft) {
        if (minecraft.level != null && minecraft.hitResult instanceof BlockHitResult hit
                && minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof ChiseledBookShelfBlockEntity shelf) {
            BlockState state = shelf.getBlockState();
            var slot = ((ChiseledBookShelfBlock) state.getBlock()).getHitSlot(hit, state.getValue(ChiseledBookShelfBlock.FACING));
            if (slot.isPresent()) {
                return shelf.getItem(slot.getAsInt());
            }
        }
        return ItemStack.EMPTY;
    }
}
