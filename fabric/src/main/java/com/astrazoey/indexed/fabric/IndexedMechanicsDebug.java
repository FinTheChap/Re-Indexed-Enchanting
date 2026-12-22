package com.astrazoey.indexed.fabric;

import com.astrazoey.indexed.Constants;
import com.astrazoey.indexed.registry.IndexedItems;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Dev-only PASS/FAIL checks behind {@code /indexeddebug mechanics}. */
final class IndexedMechanicsDebug {

    private static CommandContext<CommandSourceStack> ctx;
    private static ServerLevel level;
    private static Registry<Enchantment> registry;
    private static int failures;

    private IndexedMechanicsDebug() {
    }

    static int run(CommandContext<CommandSourceStack> context) {
        ctx = context;
        level = context.getSource().getLevel();
        registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        failures = 0;
        section("anvil", IndexedMechanicsDebug::anvil);
        section("anvil block", IndexedMechanicsDebug::anvilBlock);
        say("== mechanics done, failures: " + failures);
        return failures == 0 ? 1 : 0;
    }

    private static void section(String name, Runnable checks) {
        say("== " + name);
        try {
            checks.run();
        } catch (Exception e) {
            failures++;
            say("  FAIL exception: " + e);
            Constants.LOG.error("indexeddebug mechanics failed", e);
        }
    }

    private static void say(String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }

    private static void check(String label, Object expected, Object got) {
        boolean ok = expected.equals(got);
        if (!ok) {
            failures++;
        }
        say("  " + (ok ? "PASS " : "FAIL ") + label + ": " + got + (ok ? "" : " (expected " + expected + ")"));
    }

    private static ItemStack stack(Item item, Object... enchants) {
        ItemStack stack = new ItemStack(item);
        EnchantmentHelper.updateEnchantments(stack, m -> {
            for (int i = 0; i < enchants.length; i += 2) {
                @SuppressWarnings("unchecked") ResourceKey<Enchantment> key = (ResourceKey<Enchantment>) enchants[i];
                m.set(registry.getOrThrow(key), (int) enchants[i + 1]);
            }
        });
        return stack;
    }

    private static ItemStack damaged(ItemStack stack) {
        stack.setDamageValue(stack.getMaxDamage() - 1);
        return stack;
    }

    // ---------------------------------------------------------------- Anvil

    /** "cost/damage/pickup" of the anvil output, or "none". */
    private static String anvil(ItemStack left, ItemStack right) {
        FakePlayer player = FakePlayer.get(level);
        player.experienceLevel = 100;
        AnvilMenu menu = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.create(level, BlockPos.ZERO));
        menu.getSlot(0).set(left);
        menu.getSlot(1).set(right);
        menu.createResult();
        ItemStack result = menu.getSlot(2).getItem();
        return result.isEmpty() ? "none" : menu.getCost() + "/" + result.getDamageValue() + "/" + menu.getSlot(2).mayPickup(player);
    }

    private static void anvil() {
        check("book onto sword costs the output's total (V+II = 12+2)", "14/0/true",
                anvil(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5), stack(Items.ENCHANTED_BOOK, Enchantments.LOOTING, 2)));
        check("books add up (III+II = V = 12)", "12/0/true",
                anvil(stack(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 3), stack(Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 2)));
        check("full gold sword is capped at 30", "30/0/true",
                anvil(stack(Items.GOLDEN_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 5, Enchantments.UNBREAKING, 5),
                        stack(Items.ENCHANTED_BOOK, Enchantments.SMITE, 5)));
        check("curses are free", "1/0/true",
                anvil(stack(Items.IRON_SWORD), stack(Items.ENCHANTED_BOOK, Enchantments.VANISHING_CURSE, 1)));
        check("one diamond fully repairs, half the total (12+12 -> 12)", "12/0/true",
                anvil(damaged(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 5)), new ItemStack(Items.DIAMOND)));
        check("unenchanted repair costs 1", "1/0/true", anvil(damaged(stack(Items.IRON_SWORD)), new ItemStack(Items.IRON_INGOT)));
        check("netherite + scrap", "1/0/true", anvil(damaged(stack(Items.NETHERITE_PICKAXE)), new ItemStack(Items.NETHERITE_SCRAP)));
        check("netherite + ingot", "none", anvil(damaged(stack(Items.NETHERITE_PICKAXE)), new ItemStack(Items.NETHERITE_INGOT)));
        check("trident + prismarine shard", "1/0/true", anvil(damaged(stack(Items.TRIDENT)), new ItemStack(Items.PRISMARINE_SHARD)));
        for (Item item : new Item[]{Items.BOW, Items.CROSSBOW, Items.FISHING_ROD}) {
            check(item + " + string", "1/0/true", anvil(damaged(stack(item)), new ItemStack(Items.STRING)));
        }
        check("Vitalis stays free", "0/0/true", anvil(damaged(stack(Items.IRON_SWORD)), new ItemStack(IndexedItems.VITALIS, 64)));
        check("Overcharged can't be repaired", "false", anvil(damaged(stack(Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 5,
                Enchantments.SMITE, 5)), new ItemStack(Items.DIAMOND)).replaceAll(".*/", ""));
    }

    // ---------------------------------------------------------------- Repairing placed anvils

    private static void anvilBlock() {
        BlockPos pos = new BlockPos(0, 200, 0);
        FakePlayer player = FakePlayer.get(level);
        ItemStack iron = new ItemStack(Items.IRON_BLOCK, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, iron);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.DAMAGED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.WEST));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        level.getBlockState(pos).useItemOn(iron, level, player, InteractionHand.MAIN_HAND, hit);
        check("first block", Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.WEST), level.getBlockState(pos));
        level.getBlockState(pos).useItemOn(iron, level, player, InteractionHand.MAIN_HAND, hit);
        check("second block", Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.WEST), level.getBlockState(pos));
        level.getBlockState(pos).useItemOn(iron, level, player, InteractionHand.MAIN_HAND, hit);
        check("iron blocks left (undamaged anvil uses none)", 1, iron.getCount());
        level.removeBlock(pos, false);
        level.removeBlock(pos.below(), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
