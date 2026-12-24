package com.astrazoey.indexed.mixin;

import net.minecraft.world.item.enchantment.Enchantment;
import java.util.Map;
import com.astrazoey.indexed.EnchantingType;
import com.astrazoey.indexed.EnchantingTypes;
import com.astrazoey.indexed.MaxEnchantingSlots;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemMixin implements MaxEnchantingSlots {
    @Shadow public abstract Item asItem();

    public int usedEnchantingSlots = 0;
    public EnchantingType enchantingType;


    /** Makes other tools enchantable. */
    @Inject(method = "getEnchantmentValue", at = @At("HEAD"), cancellable = true)
    private void indexed$enchantableTools(CallbackInfoReturnable<Integer> cir) {
        Item item = this.asItem();
        if (item == Items.ELYTRA || item == Items.FLINT_AND_STEEL || item == Items.SHEARS || item == Items.SHIELD || item == Items.BRUSH) {
            cir.setReturnValue(1);
        }
    }

    @Override
    public EnchantingType getEnchantingType(ItemStack stack) {
        return enchantingType != null ? enchantingType : EnchantingTypes.automatic(stack);
    }

    @Override
    public void setEnchantingType(EnchantingType enchantingType) {
        this.enchantingType = enchantingType;
    }


    @Override
    public int getEnchantingSlots(ItemStack itemStack) {
        Map<Enchantment, Integer> itemEnchantments = EnchantmentHelper.getEnchantments(itemStack);

        int totalLevels = 0;

        for(var enchantmentEntry : itemEnchantments.entrySet()) {
            if(enchantmentEntry.getKey().isCurse()) {
                totalLevels -= enchantmentEntry.getValue();
            } else {
                totalLevels += enchantmentEntry.getValue();
            }
        }

        usedEnchantingSlots = totalLevels;

        return totalLevels;
    }

}
