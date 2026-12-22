package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.EnchantingTableOffer;
import com.astrazoey.indexed.registry.IndexedDataComponents;
import com.astrazoey.indexed.registry.IndexedItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Replaces vanilla's enchanting table rolls and prices with {@link EnchantingTableOffer}. */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantingTableOfferMixin {

    @Unique
    private static final String CLICK_LAMBDA = "lambda$clickMenuButton$0(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/world/entity/player/Player;ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V";

    @Shadow @Final private Container enchantSlots;
    @Shadow @Final private ContainerLevelAccess access;
    @Shadow @Final private RandomSource random;
    @Shadow @Final private DataSlot enchantmentSeed;
    @Shadow @Final public int[] costs;
    @Shadow @Final public int[] enchantClue;
    @Shadow @Final public int[] levelClue;

    @Shadow public abstract void slotsChanged(Container container);

    @Unique
    private final EnchantingTableOffer[] indexed$offers = {EnchantingTableOffer.NONE, EnchantingTableOffer.NONE, EnchantingTableOffer.NONE};

    @Unique
    private static boolean indexed$canEnchant(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(IndexedItems.GOLD_BOUND_BOOK) ? !stack.isEnchanted() : stack.isEnchantable());
    }

    @Unique
    private EnchantingTableOffer indexed$roll(Level level, BlockPos pos, ItemStack stack, int slot) {
        this.random.setSeed(this.enchantmentSeed.get() + slot);
        return EnchantingTableOffer.roll(level, pos, stack, this.random);
    }

    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void indexed$rollOffers(Container container, CallbackInfo ci) {
        ItemStack stack = this.enchantSlots.getItem(0);
        if (container != this.enchantSlots || !indexed$canEnchant(stack)) {
            return; // vanilla clears the buttons
        }
        ci.cancel();
        this.access.execute((level, pos) -> {
            var ids = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).asHolderIdMap();
            for (int slot = 0; slot < 3; slot++) {
                EnchantingTableOffer offer = indexed$roll(level, pos, stack, slot);
                this.indexed$offers[slot] = offer;
                this.costs[slot] = offer.requiredLevels();
                EnchantmentInstance clue = offer.enchantments().isEmpty() ? null : offer.enchantments().getFirst();
                this.enchantClue[slot] = clue == null ? -1 : ids.getId(clue.enchantment());
                this.levelClue[slot] = clue == null ? -1 : clue.level();
            }
            ((EnchantmentMenu) (Object) this).broadcastChanges();
        });
    }

    @Inject(method = "getEnchantmentList", at = @At("HEAD"), cancellable = true)
    private void indexed$useOffer(RegistryAccess registryAccess, ItemStack stack, int slot, int cost, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        cir.setReturnValue(this.indexed$offers[slot].enchantments());
    }

    /** Lapis and levels paid: a tenth of the required levels, rounded up. */
    @ModifyVariable(method = "clickMenuButton", at = @At("STORE"), name = "enchantmentCost")
    private int indexed$payTenth(int enchantmentCost) {
        return Math.ceilDiv(this.costs[enchantmentCost - 1], 10);
    }

    /** If the shelves changed since the offer was shown, show the new offer instead of enchanting. */
    @Inject(method = CLICK_LAMBDA, at = @At("HEAD"), cancellable = true)
    private void indexed$checkOffer(ItemStack stack, int slot, Player player, int cost, ItemStack currency, Level level, BlockPos pos, CallbackInfo ci) {
        if (!indexed$roll(level, pos, stack, slot).equals(this.indexed$offers[slot])) {
            this.slotsChanged(this.enchantSlots);
            ci.cancel();
        }
    }

    @Inject(method = CLICK_LAMBDA, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;onEnchantmentPerformed(Lnet/minecraft/world/item/ItemStack;I)V"))
    private void indexed$wearBooks(ItemStack stack, int slot, Player player, int cost, ItemStack currency, Level level, BlockPos pos, CallbackInfo ci) {
        if (!player.hasInfiniteMaterials()) {
            this.indexed$offers[slot].wearBooks(level, level.getRandom());
        }
    }

    @Redirect(method = CLICK_LAMBDA, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;transmuteCopy(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack indexed$markPlainBook(ItemStack stack, ItemLike item) {
        ItemStack book = stack.transmuteCopy(item);
        if (stack.is(Items.BOOK)) {
            book.set(IndexedDataComponents.TABLE_BOOK, Unit.INSTANCE);
        }
        return book;
    }
}
