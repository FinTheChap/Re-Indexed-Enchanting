package com.astrazoey.indexed.network;

import com.astrazoey.indexed.CommonClass;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The exact item each enchanting table button gives. */
public record EnchantingPreviewS2CPayload(int containerId, List<ItemStack> results) implements CustomPacketPayload {

    public static final Type<EnchantingPreviewS2CPayload> ID = new Type<>(CommonClass.id("enchanting_preview"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EnchantingPreviewS2CPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EnchantingPreviewS2CPayload::containerId,
            ItemStack.OPTIONAL_LIST_STREAM_CODEC, EnchantingPreviewS2CPayload::results,
            EnchantingPreviewS2CPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
