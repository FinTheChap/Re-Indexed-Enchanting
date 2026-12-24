package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import net.minecraft.resources.ResourceLocation;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.Fishing;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {

    @Shadow
    @Final
    private int luck;

    @Shadow
    public abstract Player getPlayerOwner();

    /** The player's own luck is part of the bait power, so it replaces vanilla's bonus. */
    @ModifyArg(method = "retrieve", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootParams$Builder;withLuck(F)Lnet/minecraft/world/level/storage/loot/LootParams$Builder;"))
    private float indexed$luck(float vanilla) {
        FishingHook hook = (FishingHook) (Object) this;
        if (!MechanicSettings.get().new_fishing) {
            return vanilla;
        }
        return Fishing.seaLuck(hook, getPlayerOwner(), luck) + (Fishing.isBaitOn(hook.level()) ? Fishing.power(hook) : getPlayerOwner().getLuck());
    }

    @ModifyArg(method = "retrieve", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootDataManager;getLootTable(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/world/level/storage/loot/LootTable;"))
    private ResourceLocation indexed$lootTable(ResourceLocation vanilla) {
        return MechanicSettings.get().new_fishing ? CommonClass.FISHING : vanilla;
    }

    /** One bait per catch, used up after the loot was rolled with it. */
    @WrapOperation(method = "retrieve", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> indexed$useBait(LootTable table, LootParams params, Operation<ObjectArrayList<ItemStack>> original) {
        ObjectArrayList<ItemStack> items = original.call(table, params);
        ItemStack offhand = getPlayerOwner().getOffhandItem();
        if (Fishing.isBaitOn(getPlayerOwner().level()) && Fishing.bait(offhand) > 0) {
            if (getPlayerOwner() instanceof ServerPlayer player) {
                CommonClass.USE_BAIT.trigger(player);
                if (Fishing.power((FishingHook) (Object) this) >= Fishing.MAX_POWER) {
                    CommonClass.FULL_BAIT_POWER.trigger(player);
                }
            }
            if (!getPlayerOwner().getAbilities().instabuild) {
                offhand.shrink(1);
            }
        }
        return items;
    }
}
