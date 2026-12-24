package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.CommonClass;
import com.google.gson.JsonElement;
import com.mojang.serialization.Decoder;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric's enchantment event gives no access to the registries being loaded in 1.21.11, so they're remembered here. */
@Mixin(RegistryDataLoader.class)
public class RegistryDataLoaderMixin {

    @Inject(method = "loadElementFromResource", at = @At("HEAD"))
    private static void indexed$rememberRegistries(WritableRegistry<?> registry, Decoder<?> decoder, RegistryOps<JsonElement> ops, ResourceKey<?> key, Resource resource, RegistrationInfo info, CallbackInfo ci) {
        CommonClass.LOADING_REGISTRIES.set(ops);
    }

    @Inject(method = "loadElementFromResource", at = @At("RETURN"))
    private static void indexed$forgetRegistries(WritableRegistry<?> registry, Decoder<?> decoder, RegistryOps<JsonElement> ops, ResourceKey<?> key, Resource resource, RegistrationInfo info, CallbackInfo ci) {
        CommonClass.LOADING_REGISTRIES.remove();
    }
}
