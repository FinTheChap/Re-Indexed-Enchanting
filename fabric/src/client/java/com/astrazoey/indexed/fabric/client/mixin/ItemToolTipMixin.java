package com.astrazoey.indexed.fabric.client.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.fabric.client.ClientEnchantingConfigHolder;
import com.astrazoey.indexed.EnchantabilityConfig;
import com.astrazoey.indexed.EnchantingTableOffer;
import com.astrazoey.indexed.EnchantingType;
import com.astrazoey.indexed.Fishing;
import com.astrazoey.indexed.MaxEnchantingSlots;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

@Mixin(ItemStack.class)
public class ItemToolTipMixin {

    @Unique
    private static void indexed$addShelfRules(ItemStack stack, List<Component> list) {
        if (!Minecraft.getInstance().hasShiftDown()) {
            list.add(Component.translatable("item.indexed.shelf.hint").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        list.add(Component.translatable("item.indexed.shelf.copy").withStyle(ChatFormatting.GRAY));
        MechanicSettings settings = MechanicSettings.forSide(true);
        if (settings.book_wear_chance > 0 && enchantments.keySet().stream().anyMatch(e -> !IndexedEnchantmentTags.isShelfOnly(e))) {
            list.add(Component.translatable("item.indexed.shelf.wear", settings.book_wear_chance).withStyle(ChatFormatting.GRAY));
        }
        if (settings.dnt_book_wear_chance > 0 && enchantments.keySet().stream().anyMatch(IndexedEnchantmentTags::isShelfOnly)) {
            list.add(Component.translatable("item.indexed.shelf.wear_dnt", settings.dnt_book_wear_chance).withStyle(ChatFormatting.GRAY));
        }
        if (settings.level_five_needs_book && enchantments.entrySet().stream().anyMatch(e -> Math.min(e.getIntValue(), EnchantingTableOffer.maxLevel(e.getKey())) > EnchantingTableOffer.MAX_LEVEL_WITHOUT_BOOK)) {
            list.add(Component.translatable("item.indexed.shelf.level_five").withStyle(ChatFormatting.GRAY));
        }
    }

    @Inject(method="getTooltipLines", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;addDetailsToTooltip(Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/TooltipFlag;Ljava/util/function/Consumer;)V"), locals = LocalCapture.CAPTURE_FAILHARD)
    public void appendTooltip(Item.TooltipContext context, @Nullable Player player, TooltipFlag type, CallbackInfoReturnable<List<Component>> cir, TooltipDisplay tooltipDisplayComponent, List list) {

        ItemStack stack = (ItemStack) (Object) this;
        MechanicSettings settings = MechanicSettings.forSide(true);
        boolean extraTooltips = MechanicSettings.get().extra_tooltips;
        boolean bait = extraTooltips && settings.new_fishing && settings.bait_power;

        if (stack.has(com.astrazoey.indexed.registry.IndexedDataComponents.TABLE_BOOK)) {
            list.add(Component.translatable("item.indexed.table_book").withStyle(ChatFormatting.DARK_GRAY));
        }

        if (stack.is(Items.ENCHANTED_BOOK)) {
            var enchantments = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet();
            MutableComponent biomes = Component.empty();
            for (String biome : com.astrazoey.indexed.registry.IndexedEnchantmentTags.VILLAGER_BIOMES) {
                if (enchantments.stream().anyMatch(e -> e.is(com.astrazoey.indexed.registry.IndexedEnchantmentTags.biomeTrades(biome)))) {
                    biomes.append(biomes.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("item.indexed.sold_in." + biome));
                }
            }
            if (!biomes.getSiblings().isEmpty()) {
                list.add(Component.translatable("item.indexed.sold_in", biomes).withStyle(ChatFormatting.DARK_GREEN));
            }
            if (extraTooltips && settings.new_enchanting_table && settings.shelf_copies && !stack.has(com.astrazoey.indexed.registry.IndexedDataComponents.TABLE_BOOK)) {
                indexed$addShelfRules(stack, list);
            }
        }

        int baitPower = Fishing.bait(stack);
        if (bait && baitPower > 0) {
            list.add(Component.translatable("item.indexed.bait", baitPower).withStyle(ChatFormatting.DARK_AQUA));
        }
        if (bait && stack.is(Items.FISHING_ROD) && player != null) {
            int power = Math.max(0, (int) Fishing.power(player, player.blockPosition()));
            list.add(Component.translatable("item.indexed.bait_power", power, Fishing.MAX_POWER).withStyle(ChatFormatting.DARK_AQUA));
            if (Fishing.bait(player.getOffhandItem()) == 0) {
                list.add(Component.translatable("item.indexed.bait_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
        }

        //if not an enchanted book
        if(stack.getItem() != Items.ENCHANTED_BOOK) {
            //If enchantable, add text.

            EnchantabilityConfig config = ClientEnchantingConfigHolder.get(stack.getItem());

            EnchantingType enchantingType = MaxEnchantingSlots.getEnchantType((stack));
            if(enchantingType != null) {
                MutableComponent mutableText;
                ChatFormatting formatting;

                if(MaxEnchantingSlots.getCurrent(((ItemStack) (Object) this)) <= config.getMaxEnchantingSlots()) {
                    formatting = ChatFormatting.BLUE;
                } else {
                    formatting = ChatFormatting.RED;
                }

                mutableText = Component.translatable("item.indexed.enchantment_tooltip", MaxEnchantingSlots.getCurrent((ItemStack) (Object) this), config.getMaxEnchantingSlots()).withStyle(formatting);

                list.add(mutableText);

                // Overcharged items never get Mending repairs (ExperienceOrbMixin)
                if (formatting == ChatFormatting.RED && com.astrazoey.indexed.Overcharge.hasMending(stack)) {
                    list.add(Component.translatable("item.indexed.mending_inactive").withStyle(ChatFormatting.DARK_GRAY));
                }
            }
        }
    }

}
