package com.astrazoey.indexed.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.astrazoey.indexed.EnchantmentChanges;
import com.astrazoey.indexed.Enchants;
import com.astrazoey.indexed.EnchantingTableOffer;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.MaxEnchantingSlots;
import com.astrazoey.indexed.Overcharge;
import com.astrazoey.indexed.registry.IndexedItems;
import com.google.common.collect.Lists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import net.minecraft.advancements.critereon.EnchantedItemTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;


@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {

    //Prevents enchantments such as slow burn from being applied to armor in loot

    // ^^ zoey from the future has no idea what zoey from the past meant by this ?

    private static ThreadLocal<ItemStack> generatedItemType = new ThreadLocal<ItemStack>();


    @Inject(method = "selectEnchantment", at = @At(value = "HEAD"))
    private static void getItemStack(RandomSource random, ItemStack stack, int level, boolean treasure, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        generatedItemType.set(stack);
    }

    // Enchanting table / enchant_with_levels: a selection that would make gear Overcharged never includes Mending.
    // Mending is replaced by another candidate at the same level, so the slot count stays the same.
    @ModifyReturnValue(method = "selectEnchantment", at = @At("RETURN"))
    private static List<EnchantmentInstance> indexed$noMendingOnOvercharged(List<EnchantmentInstance> picked, RandomSource random, ItemStack stack, int level, boolean treasure) {
        return Overcharge.replaceMendingIfOvercharged(stack, picked, indexed$pool(treasure), random);
    }

    @Unique
    private static List<Enchantment> indexed$pool(boolean treasure) {
        return (treasure ? Enchants.onRandomLoot() : Enchants.inEnchantingTable()).stream().filter(e -> !IndexedEnchantmentTags.isLootOnly(e)).toList();
    }

    @ModifyConstant(method = "selectEnchantment", constant = @Constant(intValue = 50, ordinal = 0))
    private static int increaseGoldBookEffectiveness(int constant) {
        if(generatedItemType.get().is(IndexedItems.GOLD_BOUND_BOOK)) {
            return 10;
        } else {
            return constant;
        }
    }

    @Inject(method = "getAvailableEnchantmentResults", at = @At(value = "HEAD"), cancellable = true)
    private static void checkAcceptableEnchantments(int level, ItemStack stack, boolean treasure, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        List<EnchantmentInstance> returnList = Lists.newArrayList();
        boolean gilded = stack.is(IndexedItems.GOLD_BOUND_BOOK);
        boolean book = gilded || stack.is(Items.BOOK);
        for (Enchantment enchantment : indexed$pool(treasure)) {
            if (!book && !enchantment.category.canEnchant(stack.getItem())) {
                continue;
            }
            // Forgery, Unbreaking and Mending are limited in the enchanting table (the Enchanted effect can still boost them)
            for (int j = EnchantingTableOffer.maxLevel(enchantment); j >= enchantment.getMinLevel(); j--) {
                if (level >= enchantment.getMinCost(j) && level <= enchantment.getMaxCost(j)) {
                    returnList.add(new EnchantmentInstance(enchantment, j));
                    break;
                }
            }
        }
        cir.setReturnValue(returnList);
    }

    /** Gilded Books turn into enchanted books like plain ones (enchant_with_levels loot). */
    @Redirect(method = "enchantItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean indexed$isGoldBoundBookWhenEnchanting(ItemStack itemStack, net.minecraft.world.item.Item item) {
        return itemStack.is(Items.BOOK) || itemStack.is(IndexedItems.GOLD_BOUND_BOOK);
    }

    @ModifyReturnValue(method = "getSneakingSpeedBonus", at = @At("RETURN"))
    private static float indexed$swiftSneak(float bonus) {
        return EnchantmentChanges.areNerfsOn() ? bonus * 2 / 3 : bonus; // 10% per level instead of 15%
    }
}

@Mixin(EnchantmentMenu.class)
class TakeEnchantment {

    @Unique
    ThreadLocal<Integer> effectLevel = new ThreadLocal<Integer>();

    @Shadow @org.spongepowered.asm.mixin.Final
    private RandomSource random;

    @Shadow
    private List<EnchantmentInstance> getEnchantmentList(ItemStack stack, int slot, int cost) {
        throw new AssertionError();
    }

    //Grant Gold Book Enchantment
    @Inject(method = "method_17410", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/EnchantedItemTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;I)V"))
    public void grantGoldBookAdvancement(ItemStack itemStack, int i, Player playerEntity, int j, ItemStack itemStack2, Level world, BlockPos pos, CallbackInfo ci) {
        if(itemStack.is(IndexedItems.GOLD_BOUND_BOOK)) {
            CommonClass.ENCHANT_GOLD_BOOK.trigger((ServerPlayer) playerEntity);
        }
    }

    //Get Player Enchanted Level
    @Inject(method = "method_17410", at = @At(value = "HEAD"))
    public void getPlayerEnchantedLevel(ItemStack itemStack, int i, Player playerEntity, int j, ItemStack itemStack2, Level world, BlockPos pos, CallbackInfo ci) {
        try {
            effectLevel.set(playerEntity.getEffect(CommonClass.ENCHANTED_STATUS_EFFECT).getAmplifier()+1);
        } catch (NullPointerException e) {
            effectLevel.set(0);
        }

        if(effectLevel.get() > 0) {
            if(playerEntity instanceof ServerPlayer) {
                CommonClass.ENCHANTED_ADVANCEMENT.trigger((ServerPlayer) playerEntity);
            }
        }

    }

    //Take Enchanted Status Effect Into Account
    @Redirect(method = "method_17410", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/EnchantmentMenu;getEnchantmentList(Lnet/minecraft/world/item/ItemStack;II)Ljava/util/List;"))
    public List<EnchantmentInstance> enchantedStatusEffect(EnchantmentMenu instance, ItemStack stack, int slot, int cost) {
        return EnchantingTableOffer.boost(stack, getEnchantmentList(stack, slot, cost), effectLevel.get(), this.random);
    }

    //Grant Overcharged Advancement
    @Redirect(method = "method_17410", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/EnchantedItemTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;I)V"))
    public void grantOverchargedAdvancement(EnchantedItemTrigger instance, ServerPlayer player, ItemStack stack, int levels) {

        if(MaxEnchantingSlots.getEnchantType(stack) != null) {
            if(MaxEnchantingSlots.getCurrent(stack) > MaxEnchantingSlots.getEnchantType(stack).getMaxEnchantingSlots()) {
                CommonClass.OVERCHARGE_ITEM.trigger(player);
            }
        }

        instance.trigger(player, stack, levels);

    }
}
