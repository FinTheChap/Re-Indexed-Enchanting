package com.astrazoey.indexed;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.biome.Biome;

/** Bait power (bait, luck and a full moon) and the weather boosts to Luck of the Sea. Together they are the luck of a catch. */
public final class Fishing {

    public static final int MAX_POWER = 6;
    public static final int MAX_SEA_LUCK = 8;
    private static final int MAX_EFFECT_LUCK = 2;
    private static final int WEATHER_BOOST = 2;

    private Fishing() {
    }

    /** Bait in the off hand is worth 1 to 3 (tags indexed:bait/...), anything else 0. */
    public static int bait(ItemStack stack) {
        for (int power = 3; power > 0; power--) {
            if (stack.is(baitTag(power))) {
                return power;
            }
        }
        return 0;
    }

    private static TagKey<Item> baitTag(int power) {
        return TagKey.create(Registries.ITEM, CommonClass.id("bait/" + power));
    }

    /** Bad Luck still counts against you, as in vanilla. */
    static float power(int bait, float luck, boolean fullMoon) {
        return Math.min(MAX_POWER, bait + Math.min(MAX_EFFECT_LUCK, luck) + (fullMoon ? 1 : 0));
    }

    /** Levels above 8 (only possible with commands) are kept, but not boosted. */
    static int seaLuck(int enchantment, boolean rain, boolean conduit) {
        int boosted = enchantment + (rain ? WEATHER_BOOST : 0) + (conduit ? WEATHER_BOOST : 0);
        return Math.max(enchantment, Math.min(MAX_SEA_LUCK, boosted));
    }

    public static float power(FishingHook hook) {
        Player player = hook.getPlayerOwner();
        return player == null ? 0 : power(player, hook.blockPosition());
    }

    public static float power(Player player, BlockPos pos) {
        if (!isBaitOn(player.level())) {
            return 0;
        }
        return power(bait(player.getOffhandItem()), player.getLuck(), isFullMoon(player.level(), pos));
    }

    /** Whether bait does anything: part of the new fishing, with its own switch. */
    public static boolean isBaitOn(Level level) {
        MechanicSettings settings = MechanicSettings.forSide(level.isClientSide());
        return settings.new_fishing && settings.bait_power;
    }

    public static int seaLuck(FishingHook hook, Player player, int enchantment) {
        if (!MechanicSettings.get().fishing_weather_boost) {
            return enchantment;
        }
        return seaLuck(enchantment, hook.level().isRainingAt(hook.blockPosition().above()), player.hasEffect(MobEffects.CONDUIT_POWER));
    }

    private static boolean isFullMoon(Level level, BlockPos pos) {
        return level.isDarkOutside() && level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, pos) == MoonPhase.FULL_MOON;
    }

    /** "sea" for oceans, beaches and rivers, otherwise the type of villager living there. */
    public static String biome(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_RIVER)
                ? "sea" : BiomeVillagers.knownType(VillagerType.byBiome(biome), biome);
    }

    /** The best book level goes from II to V with the power, the lowest from I to III. */
    public static int minBookLevel(float power) {
        return 1 + (int) Math.max(0, power) / 3;
    }

    public static int maxBookLevel(float power) {
        return 2 + (int) Math.max(0, power) / 2;
    }
}
