package com.astrazoey.indexed.network;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.EnchantabilityConfig;
import com.astrazoey.indexed.IndexedConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Server config the client needs: per-item enchanting caps, and the linear XP settings
 * (so the client XP bar matches the server, e.g. on servers with enable_linear_xp=false).
 */
public record ConfigS2CPayload(Map<String, EnchantabilityConfig> configList, boolean linearXp, int linearXpAmount, String mechanics) {
    public static final ResourceLocation ID = CommonClass.id("config");

    public static ConfigS2CPayload fromConfig(IndexedConfig config) {
        return new ConfigS2CPayload(config.getConfigList(), config.isEnableLinearXp(), config.getLinearXpAmount(), config.getMechanics().toJson());
    }

    public static ConfigS2CPayload read(FriendlyByteBuf buf) {
        return new ConfigS2CPayload(buf.readMap(FriendlyByteBuf::readUtf, b -> {
            EnchantabilityConfig config = new EnchantabilityConfig(0, 0);
            config.setMaxEnchantingSlots(b.readVarInt());
            config.setRepairScaling(b.readFloat());
            return config;
        }), buf.readBoolean(), buf.readVarInt(), buf.readUtf());
    }

    public FriendlyByteBuf write(FriendlyByteBuf buf) {
        buf.writeMap(configList, FriendlyByteBuf::writeUtf, (b, config) -> {
            b.writeVarInt(config.getMaxEnchantingSlots());
            b.writeFloat(config.getRepairScaling());
        });
        buf.writeBoolean(linearXp);
        buf.writeVarInt(linearXpAmount);
        buf.writeUtf(mechanics);
        return buf;
    }
}
