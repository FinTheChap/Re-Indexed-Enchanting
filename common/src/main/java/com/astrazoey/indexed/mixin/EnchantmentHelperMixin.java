package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.MaxEnchantingSlots;
import com.astrazoey.indexed.Overcharge;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import com.astrazoey.indexed.registry.IndexedEnchantmentComponents;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.astrazoey.indexed.registry.IndexedItems;
import net.minecraft.server.level.ServerLevel;
import com.google.common.collect.Lists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.advancements.triggers.EnchantedItemTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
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

import static java.lang.Math.min;

@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {

    //Prevents enchantments such as slow burn from being applied to armor in loot

    // ^^ zoey from the future has no idea what zoey from the past meant by this ?

    private static ThreadLocal<ItemStack> generatedItemType = new ThreadLocal<ItemStack>();


    // Special Infinity behaviour: Infinity I has a 60% chance to keep the arrow, +10% per level (100% at V)
    @Inject(method = "processAmmoUse", at = @At(value = "HEAD"), cancellable = true)
    private static void indexed$replenishProjectile(ServerLevel level, ItemStack weapon, ItemStack projectile, int baseAmmoUse, CallbackInfoReturnable<Integer> cir) {
        int infinityLevel = IndexedEnchantmentComponents.getListValue(IndexedEnchantmentComponents.REPLENISH_PROJECTILE, level.getRandom(), weapon);
        double infinityChance = 0.5d + (infinityLevel * 0.1d);
        if (infinityLevel > 0 && infinityChance > level.getRandom().nextDouble()) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "selectEnchantment", at = @At(value = "HEAD"))
    private static void getItemStack(RandomSource random, ItemStack stack, int level, Stream<Holder<Enchantment>> possibleEnchantments, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        generatedItemType.set(stack);
    }

    // Candidate pool of the current selectEnchantment call, kept so Mending can be swapped for another candidate
    @Unique
    private static final ThreadLocal<List<Holder<Enchantment>>> indexed$selectionPool = new ThreadLocal<>();

    @ModifyVariable(method = "selectEnchantment", at = @At("HEAD"), argsOnly = true)
    private static Stream<Holder<Enchantment>> indexed$capturePool(Stream<Holder<Enchantment>> possibleEnchantments) {
        List<Holder<Enchantment>> pool = possibleEnchantments.toList();
        indexed$selectionPool.set(pool);
        return pool.stream();
    }

    // Enchanting table / enchant_with_levels: a selection that would make gear Overcharged never includes Mending.
    // Mending is replaced by another candidate at the same level, so the slot count stays the same.
    @Inject(method = "selectEnchantment", at = @At("RETURN"), cancellable = true)
    private static void indexed$noMendingOnOvercharged(RandomSource random, ItemStack stack, int level, Stream<Holder<Enchantment>> possibleEnchantments, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        List<Holder<Enchantment>> pool = indexed$selectionPool.get();
        indexed$selectionPool.remove();
        List<EnchantmentInstance> picked = cir.getReturnValue();
        if (pool != null) {
            List<EnchantmentInstance> result = Overcharge.replaceMendingIfOvercharged(stack, picked, pool, random);
            if (result != picked) {
                cir.setReturnValue(result);
            }
        }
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
    private static void checkAcceptableEnchantments(int level, ItemStack stack, Stream<Holder<Enchantment>> possibleEnchantments, CallbackInfoReturnable<List<EnchantmentInstance>> cir) {

        List<EnchantmentInstance> returnList = Lists.<EnchantmentInstance>newArrayList();

        boolean bl = stack.is(Items.BOOK) || stack.is(IndexedItems.GOLD_BOUND_BOOK);

        possibleEnchantments.filter(enchantment -> doStuff(enchantment, stack) || bl).forEach(enchantmentx -> {
            Enchantment enchantment = (Enchantment)enchantmentx.value();

            int maxLevel = enchantment.getMaxLevel();
            int minLevel = enchantment.getMinLevel();

            // Get Forgery I only in the enchanting table (the Enchanted effect can still boost it)
            if(enchantment.effects().has(IndexedEnchantmentComponents.REDUCE_REPAIR_COST)) {
                maxLevel = 1;
            }

            // Get Unbreaking III only in the table
            else if(enchantmentx.is(Enchantments.UNBREAKING)) {
                maxLevel = 3;
            }

            // Get Mending II only in the table
            else if(enchantmentx.is(Enchantments.MENDING)) {
                maxLevel = 2;
            }




            for (int j = maxLevel; j >= minLevel; j--) {
                if (level >= enchantment.getMinCost(j) && level <= enchantment.getMaxCost(j)) {
                    returnList.add(new EnchantmentInstance(enchantmentx, j));
                    break;
                }
            }
        });


        cir.setReturnValue(returnList);
    }


    //Exclude unbreaking from Gold Bound Book enchantments
    @Unique
    private static boolean doStuff(Holder<Enchantment> enchantment, ItemStack stack) {
        if(stack.is(IndexedItems.GOLD_BOUND_BOOK)) {
            if(enchantment.is(Enchantments.UNBREAKING)) {
                return false;
            }
        }

        return enchantment.value().isPrimaryItem(stack);
    }
}


@Mixin(EnchantmentMenu.class)
class TakeEnchantment {

    @Unique
    ThreadLocal<Integer> effectLevel = new ThreadLocal<Integer>();

    @Shadow @org.spongepowered.asm.mixin.Final
    private RandomSource random;

    @Shadow
    private List<EnchantmentInstance> getEnchantmentList(RegistryAccess registryAccess, ItemStack stack, int slot, int cost) {
        throw new AssertionError();
    }

    //Grant Gold Book Enchantment
    @Inject(method = "lambda$clickMenuButton$0(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/world/entity/player/Player;ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/triggers/EnchantedItemTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;I)V"))
    public void grantGoldBookAdvancement(ItemStack itemStack, int i, Player playerEntity, int j, ItemStack itemStack2, Level world, BlockPos pos, CallbackInfo ci) {
        if(itemStack.is(IndexedItems.GOLD_BOUND_BOOK)) {
            CommonClass.ENCHANT_GOLD_BOOK.trigger((ServerPlayer) playerEntity);
        }
    }

    //Get Player Enchanted Level
    @Inject(method = "lambda$clickMenuButton$0(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/world/entity/player/Player;ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V", at = @At(value = "HEAD"))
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
    @Redirect(method = "lambda$clickMenuButton$0(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/world/entity/player/Player;ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/EnchantmentMenu;getEnchantmentList(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/ItemStack;II)Ljava/util/List;"))
    public List<EnchantmentInstance> enchantedStatusEffect(EnchantmentMenu instance, RegistryAccess registryAccess, ItemStack stack, int slot, int cost) {
        List<EnchantmentInstance> enchantments = getEnchantmentList(registryAccess, stack, slot, cost);
        Integer boost = effectLevel.get();
        if (boost != null && boost > 0 && !enchantments.isEmpty()) {
            List<EnchantmentInstance> boosted = new ArrayList<>(enchantments.size());
            for (EnchantmentInstance enchantment : enchantments) {
                boosted.add(new EnchantmentInstance(enchantment.enchantment(), min(enchantment.level() + boost, enchantment.enchantment().value().getMaxLevel())));
            }
            // The boost can push gear over its cap: Overcharged gear never gets Mending
            List<Holder<Enchantment>> pool = registryAccess.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE)
                    .map(set -> set.stream().filter(e -> !IndexedEnchantmentTags.isLootOnly(e)).toList()).orElse(List.of());
            return Overcharge.replaceMendingIfOvercharged(stack, boosted, pool, this.random);
        }
        return enchantments;
    }

    //Grant Overcharged Advancement
    @Redirect(method = "lambda$clickMenuButton$0(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/world/entity/player/Player;ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/triggers/EnchantedItemTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;I)V"))
    public void grantOverchargedAdvancement(EnchantedItemTrigger instance, ServerPlayer player, ItemStack stack, int levels) {

        if(MaxEnchantingSlots.getEnchantType(stack) != null) {
            if(MaxEnchantingSlots.getCurrent(stack) > MaxEnchantingSlots.getEnchantType(stack).getMaxEnchantingSlots()) {
                CommonClass.OVERCHARGE_ITEM.trigger(player);
            }
        }

        instance.trigger(player, stack, levels);

    }
}
