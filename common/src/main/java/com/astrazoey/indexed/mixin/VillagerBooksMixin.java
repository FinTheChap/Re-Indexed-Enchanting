package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.VillagerBooks;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerTrades;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Villager.class)
public class VillagerBooksMixin {

    @ModifyArg(method = "updateTrades", index = 2, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/npc/villager/Villager;addOffersFromItemListings(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/trading/MerchantOffers;[Lnet/minecraft/world/entity/npc/villager/VillagerTrades$ItemListing;I)V"))
    private VillagerTrades.ItemListing[] indexed$bookTrades(VillagerTrades.ItemListing[] trades) {
        return VillagerBooks.change(((Villager) (Object) this).getVillagerData(), trades);
    }
}
