package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.EnchantCosts;
import com.astrazoey.indexed.registry.IndexedDataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The grindstone's result slot: XP depends on the enchantments' level price instead of vanilla's random amount. */
@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
public class GrindstoneResultSlotMixin {

    @Shadow
    @Final
    GrindstoneMenu field_16780; // the enclosing menu

    @Unique
    private int indexed$xpPerLevel;

    @Inject(method = "onTake", at = @At("HEAD"))
    private void indexed$rememberLevelSize(Player player, ItemStack carried, CallbackInfo ci) {
        this.indexed$xpPerLevel = player.getXpNeededForNextLevel();
    }

    @Inject(method = "getExperienceAmount", at = @At("HEAD"), cancellable = true)
    private void indexed$xpFromPrice(Level level, CallbackInfoReturnable<Integer> cir) {
        if (!MechanicSettings.get().new_grindstone) {
            return;
        }
        cir.setReturnValue(indexed$xp(this.field_16780.getSlot(0).getItem()) + indexed$xp(this.field_16780.getSlot(1).getItem()));
    }

    @Unique
    private int indexed$xp(ItemStack stack) {
        return EnchantCosts.grindstoneXp(EnchantCosts.total(stack), stack.get(IndexedDataComponents.TABLE_ENCHANTED), this.indexed$xpPerLevel, MechanicSettings.get());
    }
}
