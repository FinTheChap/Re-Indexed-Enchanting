package com.astrazoey.indexed.fabric.client;

import com.astrazoey.indexed.MechanicSettings;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import com.astrazoey.indexed.fabric.client.mixin.ChiseledBookShelfBlockAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** Shows the book you're looking at in a chiseled bookshelf, below the crosshair. */
public class ChiseledShelfOverlay implements HudRenderCallback {

    @Override
    public void onHudRender(GuiGraphics graphics, float tickDelta) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack book = lookedAtBook(minecraft);
        if (!MechanicSettings.get().shelf_overlay || book.isEmpty() || minecraft.options.hideGui) {
            return;
        }
        int x = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() / 2 + 12;
        graphics.renderItem(book, x - 8, y);
        y += 20;
        List<Component> lines = ClientEnchantingPreview.describe(book);
        for (Component line : lines) {
            int width = minecraft.font.width(line);
            int backdrop = minecraft.options.getBackgroundColor(0.0F);
            if (backdrop != 0) {
                graphics.fill(x - width / 2 - 2, y - 2, x - width / 2 + width + 2, y + 11, backdrop);
            }
            graphics.drawString(minecraft.font, line, x - width / 2, y, 0xFFFFFFFF);
            y += 11;
        }
    }

    private static ItemStack lookedAtBook(Minecraft minecraft) {
        if (minecraft.level != null && minecraft.hitResult instanceof BlockHitResult hit
                && minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof ChiseledBookShelfBlockEntity shelf) {
            BlockState state = shelf.getBlockState();
            var position = ChiseledBookShelfBlockAccessor.indexed$getRelativeHit(hit, state.getValue(HorizontalDirectionalBlock.FACING));
            if (position.isPresent()) {
                return shelf.getItem(ChiseledBookShelfBlockAccessor.indexed$getHitSlot(position.get()));
            }
        }
        return ItemStack.EMPTY;
    }
}
