package com.finthechap.reindexed;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The numbers must stay the same as in the mod. */
class RulesTest {
    @Test
    void enchantmentPrices() {
        int[] prices = {1, 2, 5, 8, 12};
        for (int level = 1; level <= 5; level++) {
            assertEquals(prices[level - 1], Offer.cost(level, 5));
        }
        assertEquals(8, Offer.cost(1, 1));
    }

    @Test
    void vitalisForAFullRepair() {
        assertEquals(1, Slots.vitalisNeeded(0, 12, 0, 2));
        assertEquals(1, Slots.vitalisNeeded(-1, 12, 0, 1)); // only a curse
        assertEquals(4, Slots.vitalisNeeded(6, 12, 0, 1));
        assertEquals(13, Slots.vitalisNeeded(12, 12, 0, 2));
        assertEquals(5, Slots.vitalisNeeded(20, 20, 0, 0.7));
    }

    @Test
    void grindstoneXp() {
        assertEquals(72, Workstations.xp(12, null, 30, 20, 10));
        assertEquals(36, Workstations.xp(12, 2, 30, 20, 10));
        assertEquals(30, Workstations.xp(24, 1, 30, 20, 10)); // never more than was paid
        assertEquals(0, Workstations.xp(0, null, 30, 20, 10));
    }

    @Test
    void fishing() {
        assertArrayEquals(new int[]{70, 15, 10, 5}, Fishing.weights(0, true));
        assertArrayEquals(new int[]{58, 3, 34, 29}, Fishing.weights(12, true));
        assertArrayEquals(new int[]{70, 15, 0, 0}, Fishing.weights(0, false));
        assertArrayEquals(new int[]{0, 0, 170, 165}, Fishing.weights(80, true));
        assertEquals(4, Fishing.seaLuck(0, true, true));
        assertEquals(8, Fishing.seaLuck(5, true, true));
        assertEquals(10, Fishing.seaLuck(10, true, false));
        assertEquals(1, Fishing.minBookLevel(0));
        assertEquals(2, Fishing.maxBookLevel(0));
        assertEquals(2, Fishing.minBookLevel(4));
        assertEquals(4, Fishing.maxBookLevel(4));
    }

    @Test
    void biomesByTemperature() {
        assertEquals("snow", Biomes.byTemperature(0));
        assertEquals("taiga", Biomes.byTemperature(0.25));
        assertEquals("plains", Biomes.byTemperature(0.8));
        assertEquals("savanna", Biomes.byTemperature(1.2));
        assertEquals("desert", Biomes.byTemperature(2));
    }

    @Test
    void sameXpForEveryLevel() {
        assertEquals(1F, Experience.add(0, 30, 30));
        assertEquals(2.5F, Experience.add(0.5F, 60, 30));
        float bar = 0;
        int levels = 0;
        for (int i = 0; i < 900; i++) {
            float next = Experience.add(bar, 1, 30);
            levels += (int) next;
            bar = next - (int) next;
        }
        assertEquals(30, levels);
        assertEquals(0, bar, 0.001);
    }

    @Test
    void night() {
        assertFalse(Mobs.isNight(6000));
        assertTrue(Mobs.isNight(18000));
        assertFalse(Mobs.isNight(23500));
    }

    @Test
    void forgery() {
        assertEquals(20, Workstations.cost(45, 30, 2, 5));
        assertEquals(1, Workstations.cost(10, 30, 5, 5));
        assertEquals(7, Slots.vitalisNeeded(12, 12, 1, 2));
        assertEquals(1, Slots.vitalisNeeded(12, 12, 5, 2));
    }

    @Test
    void fortune() {
        java.util.Random random = new java.util.Random(1);
        double ores = 0, others = 0;
        for (int i = 0; i < 100_000; i++) {
            ores += Enchantments.oreTimes(random, 3);
            others += Enchantments.scaled(random, 4);
            assertEquals(3, Enchantments.scaled(random, 5));
        }
        assertEquals(1.75, ores / 100_000, 0.02);
        assertEquals(2.4, others / 100_000, 0.02);
    }

    @Test
    void changedEffects() {
        var swaps = List.of(new DungeonsAndTaverns.Swap(DungeonsAndTaverns.levels(0.5F, 0.5F), DungeonsAndTaverns.levels(0.5F, 0.4F), 2));
        var value = DungeonsAndTaverns.levels(0.5F, 0.5F);
        var json = new JsonArray();
        json.add(value);
        var object = new JsonObject();
        object.add("amount", value);
        json.add(object);
        assertEquals("[X,{\"amount\":X}]".replace("X", DungeonsAndTaverns.levels(0.5F, 0.4F).toString()), DungeonsAndTaverns.swapAll(json, swaps).toString());
        assertThrows(IllegalStateException.class, () -> DungeonsAndTaverns.swapAll(json, swaps)); // not what we expect
    }
}
