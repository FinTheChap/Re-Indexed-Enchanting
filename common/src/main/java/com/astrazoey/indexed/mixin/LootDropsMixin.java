package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.loot.LootDrops;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mixin(LootTable.class)
public class LootDropsMixin {
    @WrapMethod(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V")
    private void indexed$modifyDrops(LootContext context, Consumer<ItemStack> consumer, Operation<Void> original) {
        ResourceKey<LootTable> key = context.getLevel().getServer().reloadableRegistries().get().registry(Registries.LOOT_TABLE)
                .flatMap(tables -> tables.getResourceKey((LootTable) (Object) this)).orElse(null);
        if (key == null) {
            original.call(context, consumer);
            return;
        }
        List<ItemStack> drops = new ArrayList<>();
        original.call(context, (Consumer<ItemStack>) drops::add);
        LootDrops.LISTENERS.forEach(listener -> listener.modify(key, context, drops));
        drops.forEach(consumer);
    }
}
