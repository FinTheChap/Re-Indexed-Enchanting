package com.astrazoey.indexed.fabric.client.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.fabric.client.ClientEnchantingConfigHolder;
import com.astrazoey.indexed.EnchantabilityConfig;
import com.astrazoey.indexed.Enchants;
import com.astrazoey.indexed.EnchantingTableOffer;
import com.astrazoey.indexed.EnchantingType;
import com.astrazoey.indexed.Fishing;
import com.astrazoey.indexed.MaxEnchantingSlots;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

@Mixin(ItemStack.class)
public class ItemToolTipMixin {

    @Unique
    private static void indexed$addShelfRules(ItemStack stack, List<Component> list) {
        if (!Screen.hasShiftDown()) {
            list.add(Component.translatable("item.indexed.shelf.hint").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        var enchantments = EnchantmentHelper.getEnchantments(stack);
        list.add(Component.translatable("item.indexed.shelf.copy").withStyle(ChatFormatting.GRAY));
        MechanicSettings settings = MechanicSettings.forSide(true);
        if (settings.book_wear_chance > 0 && enchantments.keySet().stream().anyMatch(e -> !IndexedEnchantmentTags.isShelfOnly(e))) {
            list.add(Component.translatable("item.indexed.shelf.wear", settings.book_wear_chance).withStyle(ChatFormatting.GRAY));
        }
        if (settings.dnt_book_wear_chance > 0 && enchantments.keySet().stream().anyMatch(IndexedEnchantmentTags::isShelfOnly)) {
            list.add(Component.translatable("item.indexed.shelf.wear_dnt", settings.dnt_book_wear_chance).withStyle(ChatFormatting.GRAY));
        }
        if (settings.level_five_needs_book && enchantments.entrySet().stream().anyMatch(e -> Math.min(e.getValue(), EnchantingTableOffer.maxLevel(e.getKey())) > EnchantingTableOffer.MAX_LEVEL_WITHOUT_BOOK)) {
            list.add(Component.translatable("item.indexed.shelf.level_five").withStyle(ChatFormatting.GRAY));
        }
    }

    // Handed on this way because the list's local variable type differs between the game's jars
    @ModifyExpressionValue(method = "getTooltipLines", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Lists;newArrayList()Ljava/util/ArrayList;", ordinal = 0))
    private ArrayList<Component> indexed$shareLines(ArrayList<Component> lines, @Share("lines") LocalRef<List<Component>> shared) {
        shared.set(lines);
        return lines;
    }

    @Inject(method = "getTooltipLines", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getHideFlags()I"))
    public void appendTooltip(@Nullable Player player, TooltipFlag type, CallbackInfoReturnable<List<Component>> cir, @Share("lines") LocalRef<List<Component>> lines) {
        List<Component> list = lines.get();

        ItemStack stack = (ItemStack) (Object) this;
        MechanicSettings settings = MechanicSettings.forSide(true);
        boolean extraTooltips = MechanicSettings.get().extra_tooltips;
        boolean bait = extraTooltips && settings.new_fishing && settings.bait_power;

        if (Enchants.isTableBook(stack)) {
            list.add(Component.translatable("item.indexed.table_book").withStyle(ChatFormatting.DARK_GRAY));
        }

        if (stack.is(Items.ENCHANTED_BOOK)) {
            var enchantments = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack).keySet();
            MutableComponent biomes = Component.empty();
            for (String biome : com.astrazoey.indexed.registry.IndexedEnchantmentTags.VILLAGER_BIOMES) {
                if (enchantments.stream().anyMatch(e -> Enchants.is(e, com.astrazoey.indexed.registry.IndexedEnchantmentTags.biomeTrades(biome)))) {
                    biomes.append(biomes.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("item.indexed.sold_in." + biome));
                }
            }
            if (!biomes.getSiblings().isEmpty()) {
                list.add(Component.translatable("item.indexed.sold_in", biomes).withStyle(ChatFormatting.DARK_GREEN));
            }
            if (extraTooltips && settings.new_enchanting_table && settings.shelf_copies && !Enchants.isTableBook(stack)) {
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
