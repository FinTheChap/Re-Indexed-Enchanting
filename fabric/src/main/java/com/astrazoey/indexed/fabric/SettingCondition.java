package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.MechanicSettings;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.minecraft.resources.RegistryOps;

/** Loads a recipe only while its switch in the config is on. */
public record SettingCondition(String setting) implements ResourceCondition {

    static final ResourceConditionType<SettingCondition> TYPE = ResourceConditionType.create(CommonClass.id("setting"),
            Codec.STRING.fieldOf("setting").xmap(SettingCondition::new, SettingCondition::setting));

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean test(RegistryOps.RegistryInfoLookup registries) {
        return MechanicSettings.get().isRecipeOn(setting);
    }
}
