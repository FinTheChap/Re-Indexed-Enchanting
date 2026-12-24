package com.astrazoey.indexed.mixin;

import com.astrazoey.indexed.MechanicSettings;
import com.astrazoey.indexed.registry.IndexedEnchantmentTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Newly generated stronghold libraries show how an enchanting setup looks, at the wall opposite the door:
 * obsidian where the table would go, between two columns with a chiseled bookshelf each.
 */
@Mixin(StrongholdPieces.Library.class)
public abstract class StrongholdLibraryMixin extends StructurePiece {

    private StrongholdLibraryMixin(StructurePieceType type, int genDepth, BoundingBox box) {
        super(type, genDepth, box);
    }

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void indexed$addDisplay(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
                                    BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos, CallbackInfo ci) {
        if (!MechanicSettings.get().stronghold_display) {
            return;
        }
        this.placeBlock(level, Blocks.OBSIDIAN.defaultBlockState(), 6, 1, 13, chunkBB);
        indexed$column(level, random, chunkBB, 4, Direction.EAST, 2);
        indexed$column(level, random, chunkBB, 8, Direction.WEST, 1);
    }

    @Unique
    private void indexed$column(WorldGenLevel level, RandomSource random, BoundingBox chunkBB, int x, Direction facing, int books) {
        this.placeBlock(level, Blocks.BOOKSHELF.defaultBlockState(), x, 1, 13, chunkBB);
        this.placeBlock(level, Blocks.BOOKSHELF.defaultBlockState(), x, 3, 13, chunkBB);

        BlockState shelf = Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
        int firstSlot = random.nextInt(ChiseledBookShelfBlockEntity.MAX_BOOKS_IN_STORAGE - books + 1);
        for (int i = 0; i < books; i++) {
            shelf = shelf.setValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(firstSlot + i), true);
        }
        this.placeBlock(level, shelf, x, 2, 13, chunkBB);
        BlockPos pos = this.getWorldPos(x, 2, 13);
        if (chunkBB.isInside(pos) && level.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity blockEntity) {
            List<Holder<Enchantment>> options = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(EnchantmentTags.ON_RANDOM_LOOT)
                    .stream().filter(e -> !e.is(EnchantmentTags.CURSE) && !IndexedEnchantmentTags.isLootOnly(e)).toList();
            for (int i = 0; i < books; i++) {
                ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
                Holder<Enchantment> enchantment = options.get(random.nextInt(options.size()));
                book.enchant(enchantment, Math.min(1 + random.nextInt(2), enchantment.value().getMaxLevel()));
                ((ChiseledBookShelfAccessor) blockEntity).indexed$getItems().set(firstSlot + i, book); // setItem would update the world, which isn't there yet
            }
        }
    }
}
