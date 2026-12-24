package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.VillagerBooks;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerTrades;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Villager.class)
public class VillagerBooksMixin {

    @ModifyArg(method = "updateTrades", index = 1, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/npc/Villager;addOffersFromItemListings(Lnet/minecraft/world/item/trading/MerchantOffers;[Lnet/minecraft/world/entity/npc/VillagerTrades$ItemListing;I)V"))
    private VillagerTrades.ItemListing[] indexed$bookTrades(VillagerTrades.ItemListing[] trades) {
        return VillagerBooks.change(((Villager) (Object) this).getVillagerData(), trades);
    }
}
