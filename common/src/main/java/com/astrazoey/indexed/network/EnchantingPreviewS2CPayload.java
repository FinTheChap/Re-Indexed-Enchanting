package com.astrazoey.indexed.network;

import com.astrazoey.indexed.CommonClass;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The exact item each enchanting table button gives. */
public record EnchantingPreviewS2CPayload(int containerId, List<ItemStack> results) {
    public static final ResourceLocation ID = CommonClass.id("enchanting_preview");

    public static EnchantingPreviewS2CPayload read(FriendlyByteBuf buf) {
        return new EnchantingPreviewS2CPayload(buf.readVarInt(), buf.readList(FriendlyByteBuf::readItem));
    }

    public FriendlyByteBuf write(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeCollection(results, FriendlyByteBuf::writeItem);
        return buf;
    }
}
