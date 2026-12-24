package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.EnchantingTableOffer;
import com.astrazoey.indexed.network.EnchantingPreviewS2CPayload;
import com.astrazoey.indexed.registry.IndexedDataComponents;
import com.astrazoey.indexed.registry.IndexedItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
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

import java.util.ArrayList;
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
    private Player indexed$player;
    @Unique
    private int indexed$shownBoost;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void indexed$capturePlayer(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        this.indexed$player = inventory.player;
    }

    /** Switched off, the table works as in vanilla. */
    @Unique
    private boolean indexed$isOn() {
        return MechanicSettings.forSide(this.indexed$player.level().isClientSide()).new_enchanting_table;
    }

    @Unique
    private int indexed$boost() {
        MobEffectInstance effect = this.indexed$player.getEffect(CommonClass.ENCHANTED_STATUS_EFFECT);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    /** Checked every tick: refresh the preview when the Enchanted effect starts or ends. */
    @Inject(method = "stillValid", at = @At("HEAD"))
    private void indexed$refreshPreview(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer && indexed$isOn() && indexed$boost() != this.indexed$shownBoost) {
            this.slotsChanged(this.enchantSlots);
        }
    }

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
        if (!indexed$isOn() || container != this.enchantSlots || !indexed$canEnchant(stack)) {
            return; // vanilla clears the buttons
        }
        ci.cancel();
        this.access.execute((level, pos) -> {
            var ids = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).asHolderIdMap();
            this.indexed$shownBoost = indexed$boost();
            List<ItemStack> results = new ArrayList<>();
            for (int slot = 0; slot < 3; slot++) {
                EnchantingTableOffer offer = indexed$roll(level, pos, stack, slot);
                this.indexed$offers[slot] = offer;
                this.costs[slot] = offer.requiredLevels();
                EnchantmentInstance clue = offer.enchantments().isEmpty() ? null : offer.enchantments().getFirst();
                this.enchantClue[slot] = clue == null ? -1 : ids.getId(clue.enchantment());
                this.levelClue[slot] = clue == null ? -1 : clue.level();
                results.add(EnchantingTableOffer.result(stack, EnchantingTableOffer.boost(level.registryAccess(), stack, offer.enchantments(), this.indexed$shownBoost, this.random)));
            }
            if (this.indexed$player instanceof ServerPlayer player) {
                player.connection.send(new ClientboundCustomPayloadPacket(new EnchantingPreviewS2CPayload(((EnchantmentMenu) (Object) this).containerId, results)));
            }
            ((EnchantmentMenu) (Object) this).broadcastChanges();
        });
    }

    @Inject(method = "getEnchantmentList", at = @At("HEAD"), cancellable = true)
    private void indexed$useOffer(HolderGetter.Provider registryAccess, ItemStack stack, int slot, int cost, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        if (indexed$isOn()) {
            cir.setReturnValue(this.indexed$offers[slot].enchantments());
        }
    }

    /** Lapis and levels paid: a tenth of the required levels, rounded up. */
    @ModifyVariable(method = "clickMenuButton", at = @At("STORE"), name = "enchantmentCost")
    private int indexed$payTenth(int enchantmentCost) {
        return !indexed$isOn() ? enchantmentCost : Math.ceilDiv(this.costs[enchantmentCost - 1], 10);
    }

    /** If the shelves changed since the offer was shown, show the new offer instead of enchanting. */
    @Inject(method = CLICK_LAMBDA, at = @At("HEAD"), cancellable = true)
    private void indexed$checkOffer(ItemStack stack, int slot, Player player, int cost, ItemStack currency, Level level, BlockPos pos, CallbackInfo ci) {
        if (indexed$isOn() && !indexed$roll(level, pos, stack, slot).equals(this.indexed$offers[slot])) {
            this.slotsChanged(this.enchantSlots);
            ci.cancel();
        }
    }

    @Inject(method = CLICK_LAMBDA, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;onEnchantmentPerformed(Lnet/minecraft/world/item/ItemStack;I)V"))
    private void indexed$markAndWearBooks(ItemStack stack, int slot, Player player, int cost, ItemStack currency, Level level, BlockPos pos, CallbackInfo ci) {
        if (!indexed$isOn()) {
            return;
        }
        stack.set(IndexedDataComponents.TABLE_ENCHANTED, cost); // books keep it when they turn into enchanted books
        EnchantingTableOffer offer = this.indexed$offers[slot];
        boolean wornOut = !player.hasInfiniteMaterials() && offer.wearBooks(level, level.getRandom());
        if (player instanceof ServerPlayer serverPlayer && !offer.copies().isEmpty()) {
            CommonClass.COPY_SHELF_BOOK.trigger(serverPlayer);
            if (offer.copies().stream().anyMatch(copy -> copy.level() > EnchantingTableOffer.MAX_LEVEL_WITHOUT_BOOK)) {
                CommonClass.COPY_LEVEL_FIVE.trigger(serverPlayer);
            }
            if (wornOut) {
                CommonClass.WEAR_OUT_BOOK.trigger(serverPlayer);
            }
        }
    }

    @Redirect(method = CLICK_LAMBDA, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;transmuteCopy(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack indexed$markPlainBook(ItemStack stack, ItemLike item) {
        ItemStack book = stack.transmuteCopy(item);
        if (stack.is(Items.BOOK) && indexed$isOn() && MechanicSettings.get().weak_table_books) {
            book.set(IndexedDataComponents.TABLE_BOOK, Unit.INSTANCE);
        }
        return book;
    }
}
