package com.astrazoey.indexed.fabric.client;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.fabric.client.particles.CrystalHarvestParticle;
import com.astrazoey.indexed.network.ConfigS2CPayload;
import com.astrazoey.indexed.network.EnchantingPreviewS2CPayload;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import com.astrazoey.indexed.registry.IndexedParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.resources.ResourceLocation;

public class IndexedClientFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BookCovers.register();
        ClientPlayNetworking.registerGlobalReceiver(ConfigS2CPayload.ID, (client, handler, buf, sender) -> {
            ConfigS2CPayload payload = ConfigS2CPayload.read(buf);
            client.execute(() -> {
                ClientEnchantingConfigHolder.setConfig(payload.configList());
                com.astrazoey.indexed.SyncedXpSettings.set(payload.linearXp(), payload.linearXpAmount());
                com.astrazoey.indexed.MechanicSettings.setSynced(payload.mechanics());
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(EnchantingPreviewS2CPayload.ID, (client, handler, buf, sender) -> {
            EnchantingPreviewS2CPayload payload = EnchantingPreviewS2CPayload.read(buf);
            client.execute(() -> ClientEnchantingPreview.set(payload));
        });
        HudRenderCallback.EVENT.register(new ChiseledShelfOverlay());
        // Back to the local config once disconnected
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            com.astrazoey.indexed.SyncedXpSettings.clear();
            com.astrazoey.indexed.MechanicSettings.setSynced(null);
        });

        ResourceLocation identifier = new ResourceLocation(com.astrazoey.indexed.Constants.MOD_ID);
        ClientLifecycleEvents.CLIENT_STARTED.register(identifier, callbacks -> {
            com.astrazoey.indexed.Constants.LOG.info("Client started. Loading config.");
            CommonClass.loadConfig();
            // Fabric only switches the book covers on once, but the game doesn't save that by itself: they'd be off after a restart
            if (callbacks.options.resourcePacks.contains("indexed:book_covers")) {
                callbacks.options.save();
            }
        });

        // Book covers, can be switched off in the resource pack menu
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(CommonClass.id("book_covers"),
                net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(com.astrazoey.indexed.Constants.MOD_ID).orElseThrow(),
                net.minecraft.network.chat.Component.translatable("indexed.pack.book_covers"), net.fabricmc.fabric.api.resource.ResourcePackActivationType.DEFAULT_ENABLED);

        ParticleFactoryRegistry.getInstance().register(IndexedParticles.CRYSTAL_HARVEST, CrystalHarvestParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(IndexedParticles.CRYSTAL_BREAK, CrystalHarvestParticle.Factory::new);
    }
}
