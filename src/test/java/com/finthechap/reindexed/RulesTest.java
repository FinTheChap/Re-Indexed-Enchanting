package com.finthechap.reindexed;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
        assertEquals(1, Slots.vitalisNeeded(0, 12, 2));
        assertEquals(1, Slots.vitalisNeeded(-1, 12, 1)); // only a curse
        assertEquals(4, Slots.vitalisNeeded(6, 12, 1));
        assertEquals(13, Slots.vitalisNeeded(12, 12, 2));
        assertEquals(5, Slots.vitalisNeeded(20, 20, 0.7));
    }

    @Test
    void grindstoneXp() {
        assertEquals(72, Workstations.xp(12, null, 30, 20, 10));
        assertEquals(36, Workstations.xp(12, 2, 30, 20, 10));
        assertEquals(30, Workstations.xp(24, 1, 30, 20, 10)); // never more than was paid
        assertEquals(0, Workstations.xp(0, null, 30, 20, 10));
    }
}
