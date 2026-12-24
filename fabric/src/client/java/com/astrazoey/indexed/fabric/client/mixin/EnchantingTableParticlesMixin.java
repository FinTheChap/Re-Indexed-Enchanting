package com.astrazoey.indexed.fabric.client.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.EnchantingTableOffer;
import com.astrazoey.indexed.fabric.client.EnchantmentColors;
import com.astrazoey.indexed.mixin.ChiseledBookShelfAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Letters from chiseled bookshelves have the colour of an enchantment stored there. */
@Mixin(EnchantmentTableBlock.class)
public class EnchantingTableParticlesMixin {

    @Inject(method = "animateTick", at = @At("TAIL"))
    private void indexed$colouredLetters(BlockState state, Level level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!MechanicSettings.get().coloured_letters || minecraft.options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }
        for (BlockPos offset : EnchantmentTableBlock.BOOKSHELF_OFFSETS) {
            if (random.nextInt(16) != 0 || !EnchantingTableOffer.isChiseledShelf(level, pos, offset)
                    || !(level.getBlockEntity(pos.offset(offset)) instanceof ChiseledBookShelfBlockEntity shelf)) {
                continue;
            }
            List<Enchantment> stored = ((ChiseledBookShelfAccessor) shelf).indexed$getItems().stream().filter(book -> book.is(Items.ENCHANTED_BOOK))
                    .flatMap(book -> EnchantmentHelper.getEnchantments(book).keySet().stream()).toList();
            if (stored.isEmpty()) {
                continue;
            }
            Particle letter = minecraft.particleEngine.createParticle(ParticleTypes.ENCHANT,
                    pos.getX() + 0.5, pos.getY() + 2.0, pos.getZ() + 0.5,
                    offset.getX() + random.nextFloat() - 0.5, offset.getY() - random.nextFloat() - 1.0F, offset.getZ() + random.nextFloat() - 0.5);
            if (letter != null) {
                int color = EnchantmentColors.get(stored.get(random.nextInt(stored.size())));
                letter.setColor(FastColor.ARGB32.red(color) / 255F, FastColor.ARGB32.green(color) / 255F, FastColor.ARGB32.blue(color) / 255F);
            }
        }
    }
}
