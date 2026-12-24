package com.astrazoey.indexed.fabric.client;

import com.astrazoey.indexed.MaxEnchantingSlots;
import com.astrazoey.indexed.Overcharge;
import com.astrazoey.indexed.network.EnchantingPreviewS2CPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

/** Latest results of the open enchanting table's buttons, sent by the server. */
public final class ClientEnchantingPreview {

    private static EnchantingPreviewS2CPayload latest = new EnchantingPreviewS2CPayload(-1, List.of());

    private ClientEnchantingPreview() {
    }

    public static void set(EnchantingPreviewS2CPayload payload) {
        latest = payload;
    }

    public static ItemStack get(int containerId, int button) {
        return latest.containerId() == containerId && button < latest.results().size() ? latest.results().get(button) : ItemStack.EMPTY;
    }

    /** Small circle up to half of the item's slots, large above, purple when Overcharged. Books have no slots. */
    public static String icon(ItemStack result) {
        if (!Overcharge.hasCap(result)) {
            return "small";
        }
        int max = ClientEnchantingConfigHolder.get(result.getItem()).getMaxEnchantingSlots();
        int used = MaxEnchantingSlots.getCurrent(result);
        return used > max ? "overcharged" : used * 2 > max ? "large" : "small";
    }

    /** Item name, enchantments and used slots. */
    public static List<Component> describe(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().color()));
        Item.TooltipContext context = Item.TooltipContext.of(Minecraft.getInstance().level);
        for (var type : List.of(DataComponents.STORED_ENCHANTMENTS, DataComponents.ENCHANTMENTS)) {
            stack.getOrDefault(type, ItemEnchantments.EMPTY).addToTooltip(context, lines::add, TooltipFlag.NORMAL);
        }
        if (Overcharge.hasCap(stack)) {
            int max = ClientEnchantingConfigHolder.get(stack.getItem()).getMaxEnchantingSlots();
            int used = MaxEnchantingSlots.getCurrent(stack);
            lines.add(Component.translatable("item.indexed.enchantment_tooltip", used, max).withStyle(used > max ? ChatFormatting.RED : ChatFormatting.BLUE));
        }
        return lines;
    }

    /** Replaces vanilla's single clue line with the full result. */
    public static List<Component> tooltip(ItemStack result, List<Component> vanilla) {
        if (result.isEmpty()) {
            return vanilla;
        }
        List<Component> lines = describe(result);
        lines.addAll(vanilla.subList(1, vanilla.size())); // blank line, then the price
        return lines;
    }
}
