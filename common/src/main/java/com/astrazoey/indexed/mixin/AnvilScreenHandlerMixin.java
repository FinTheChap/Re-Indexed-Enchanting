package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.CommonClass;
import com.astrazoey.indexed.EnchantCosts;
import com.astrazoey.indexed.EnchantingType;
import com.astrazoey.indexed.MaxEnchantingSlots;
import com.astrazoey.indexed.registry.IndexedDataComponents;
import com.astrazoey.indexed.registry.IndexedEnchantmentComponents;
import com.astrazoey.indexed.registry.IndexedItems;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AnvilMenu.class, priority = 999)
public abstract class AnvilScreenHandlerMixin extends ItemCombinerMenu {

    @Unique
    ItemStack itemStack1;
    @Unique
    ItemStack itemStack3;

    @Unique
    int enchantLevel2;

    @Shadow
    private int repairItemCountCost;

    @Shadow @Final
    private DataSlot cost;

    //minimum amount of materials to repair an unenchanted tool
    @Unique
    int repairCost = 1;
    //how much repairing scales with number of enchantments. higher values = higher costs for more enchanted items
    @Unique
    int repairScaling = 6;

    public AnvilScreenHandlerMixin(@Nullable MenuType<?> type, int syncId, Inventory playerInventory, ContainerLevelAccess context, ItemCombinerMenuSlotDefinition forgingSlotsManager) {
        super(type, syncId, playerInventory, context, forgingSlotsManager);
    }

    //Get the items inside the anvil
    @Redirect(method = "createResult()V", at = @At(value="INVOKE", target = "Lnet/minecraft/world/Container;getItem(I)Lnet/minecraft/world/item/ItemStack;", ordinal = 0))
    public ItemStack getItemStack1(Container inventory, int slot) {
        itemStack1 = inventory.getItem(0);
        return itemStack1;
    }

    @Redirect(method = "createResult()V", at = @At(value="INVOKE", target = "Lnet/minecraft/world/Container;getItem(I)Lnet/minecraft/world/item/ItemStack;", ordinal = 1))
    public ItemStack getItemStack3(Container inventory, int slot) {
        itemStack3 = inventory.getItem(1);
        return itemStack3;
    }

    @Unique
    private int indexed$forgeryLevel(ItemStack stack) {
        return IndexedEnchantmentComponents.getValue(IndexedEnchantmentComponents.REDUCE_REPAIR_COST, this.player.getRandom(), stack);
    }

    //Change the amount of materials required for repair
    @Unique
    public int calculateRepairCost() {
        //The item's own material repairs it fully with a single item
        if(!itemStack3.is(IndexedItems.VITALIS)) {
            return 1;
        }
        EnchantingType enchantType = MaxEnchantingSlots.getEnchantType(itemStack1);
        if(enchantType != null) {
            float enchantingRatio = (float) MaxEnchantingSlots.getCurrent(itemStack1) / (float) enchantType.getMaxEnchantingSlots();
            float enchantingFactor = enchantingRatio * repairScaling;
            enchantingFactor = Math.round(enchantingFactor);
            enchantingFactor = enchantingFactor * enchantType.getRepairScaling();

            //Forgery reduces the material cost
            enchantingFactor = enchantingFactor - indexed$forgeryLevel(itemStack1) * 3 * enchantType.getRepairScaling();
            if(enchantingFactor < 0) {
                enchantingFactor = 0;
            }

            return (repairCost + (int) enchantingFactor);
        } else {
            return 4; //the default value
        }
    }

    @ModifyConstant(method = "createResult()V", constant = @Constant(intValue = 4, ordinal = 0))
    public int increaseRepairCost(int cost) {
        return calculateRepairCost();
    }

    @ModifyConstant(method = "createResult()V", constant = @Constant(intValue = 4, ordinal = 1))
    public int increaseRepairCost2(int cost) {
        return calculateRepairCost();
    }


    // Allow enchantments to add linearly
    @Redirect(method = "createResult()V", at = @At(value="INVOKE", target = "Ljava/lang/Math;max(II)I", ordinal = 0))
    public int linearEnchantment(int a, int b) {
        return indexed$usesTableBook() ? Math.max(a, b) : a + b;
    }

    @Redirect(method = "createResult()V", at = @At(value="INVOKE", target = "Lnet/minecraft/world/item/enchantment/ItemEnchantments$Mutable;getLevel(Lnet/minecraft/core/Holder;)I"))
    public int getQ(ItemEnchantments.Mutable instance, Holder<Enchantment> enchantment) {
        enchantLevel2 = instance.getLevel(enchantment);
        return enchantLevel2;
    }

    @ModifyConstant(method = "createResult()V", constant = @Constant(intValue = 1, ordinal = 2))
    public int linearEnchantmentSameValue(int q) {
        return indexed$usesTableBook() ? 0 : enchantLevel2;
    }

    // Books enchanted from a plain book at the table can't be levelled up: the higher level wins instead of adding
    @Unique
    private boolean indexed$usesTableBook() {
        return itemStack1.has(IndexedDataComponents.TABLE_BOOK) || itemStack3.has(IndexedDataComponents.TABLE_BOOK);
    }

    //Allow items to be used in the anvil for free
    @ModifyConstant(method = "createResult()V", constant = @Constant(expandZeroConditions = {Constant.Condition.LESS_THAN_OR_EQUAL_TO_ZERO}, ordinal = 2))
    public int allowAnyCost(int i) {
        if(itemStack3.isEmpty()) {
            return 0;
        } else {
            return -1;
        }
    }

    // Allow taking results that cost 0 levels (free renames / Vitalis repairs)
    @ModifyConstant(method="mayPickup", constant = @Constant(expandZeroConditions = {Constant.Condition.GREATER_THAN_ZERO}))
    public int allowAnyCostForOutput(int cost) {
        return -1;
    }

    /**
     * Overcharged results (more enchantment levels than the item's cap) can never be taken from the anvil.
     * The result is still shown so the client can label it "Overcharged!" (AnvilScreenMixin).
     * Stateless: decided from the actual result stack, so it can't go stale between createResult calls.
     */
    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void indexed$denyOverchargedResult(Player player, boolean hasItem, CallbackInfoReturnable<Boolean> cir) {
        if (indexed$isOvercharged(this.resultSlots.getItem(0))) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private static boolean indexed$isOvercharged(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        EnchantingType enchantType = MaxEnchantingSlots.getEnchantType(stack);
        return enchantType != null && MaxEnchantingSlots.getCurrent(stack) > enchantType.getMaxEnchantingSlots();
    }

    //Remove "Too Expensive!" stuff by keeping the repair cost of the item under 31.
    @Redirect(method = "createResult()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;set(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 1))
    public <T> Object removeTooExpensiveLimit(ItemStack itemStack, DataComponentType<T> type, T repairCost) {
        itemStack.set(DataComponents.REPAIR_COST, Math.min((int)repairCost, 30));
        return null;
    }

    @Unique
    private int indexed$vanillaCost;

    @Unique
    private MechanicSettings indexed$settings() {
        return MechanicSettings.forSide(this.player.level().isClientSide());
    }

    // Placeholder that passes vanilla's "cost >= 40 -> Too Expensive" check; indexed$setLevelCost sets the real cost.
    // Ordinal 5 is cost.set(clamp(...)).
    @Redirect(method = "createResult()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V", ordinal = 5))
    public void freeRepairCost(DataSlot property, int value) {
        this.indexed$vanillaCost = value;
        property.set(0);
    }

    // Level cost of the finished output: renames and Vitalis repairs are free, everything else is priced by EnchantCosts
    @Inject(method = "createResult()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AnvilMenu;broadcastChanges()V"))
    private void indexed$setLevelCost(CallbackInfo ci) {
        ItemStack result = this.resultSlots.getItem(0);
        if (result.isEmpty() || itemStack3.isEmpty() || itemStack3.is(IndexedItems.VITALIS)) {
            this.cost.set(0);
            return;
        }
        if (result.is(Items.ENCHANTED_BOOK) && indexed$usesTableBook()) {
            result.set(IndexedDataComponents.TABLE_BOOK, Unit.INSTANCE);
        }
        if (itemStack1.has(IndexedDataComponents.TABLE_ENCHANTED) || itemStack3.has(IndexedDataComponents.TABLE_ENCHANTED)) {
            result.set(IndexedDataComponents.TABLE_ENCHANTED, EnchantCosts.tableLevelsPaid(itemStack1) + EnchantCosts.tableLevelsPaid(itemStack3));
        }
        MechanicSettings settings = indexed$settings();
        if (!settings.new_anvil_costs) {
            this.cost.set(Math.clamp(this.indexed$vanillaCost, 1, settings.anvil_max_cost));
            return;
        }
        int total = EnchantCosts.total(result);
        int forgery = indexed$forgeryLevel(itemStack1);
        this.cost.set(repairItemCountCost > 0 ? EnchantCosts.repairLevels(total, forgery, settings) : EnchantCosts.combineLevels(total, forgery, settings));
    }

    @Inject(method="onTake", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;getItem(I)Lnet/minecraft/world/item/ItemStack;"))
    public void grantRepairAdvancement(Player player, ItemStack stack, CallbackInfo ci) {
        if(player instanceof ServerPlayer serverPlayer) {
            // Only grant when taking a repaired item where Vitalis was consumed as the repair material.
            if (repairItemCountCost > 0 && this.inputSlots.getItem(1).is(IndexedItems.VITALIS)) {
                CommonClass.REPAIR_ITEM.trigger(serverPlayer);
            }
        }
    }

    //Vitalis repairs everything; the item's own repair material works too
    @Redirect(method = "createResult()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isValidRepairItem(Lnet/minecraft/world/item/ItemStack;)Z"))
    public boolean repairable(ItemStack stack, ItemStack ingredient) {
        return stack.isDamageableItem() && (ingredient.is(IndexedItems.VITALIS) || indexed$settings().material_repairs && stack.isValidRepairItem(ingredient));
    }

}
