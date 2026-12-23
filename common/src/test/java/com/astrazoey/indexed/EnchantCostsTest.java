package com.astrazoey.indexed;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class EnchantCostsTest {

    private static final MechanicSettings DEFAULTS = new MechanicSettings();

    @Test
    void costRisesToSevenPlusMaxLevel() {
        assertArrayEquals(new int[]{1, 2, 5, 8, 12}, IntStream.rangeClosed(1, 5).map(level -> EnchantCosts.cost(level, 5)).toArray());
        assertEquals(8, EnchantCosts.cost(1, 1)); // Silk Touch
        for (int max = 1; max <= 10; max++) {
            assertEquals(7 + max, EnchantCosts.cost(max, max));
        }
    }

    @Test
    void combiningIsClampedAndDiscounted() {
        assertEquals(1, EnchantCosts.combineLevels(0, 0, DEFAULTS));
        assertEquals(26, EnchantCosts.combineLevels(26, 0, DEFAULTS));
        assertEquals(30, EnchantCosts.combineLevels(48, 0, DEFAULTS));
        assertEquals(20, EnchantCosts.combineLevels(48, 2, DEFAULTS));
        assertEquals(1, EnchantCosts.combineLevels(12, 5, DEFAULTS));
    }

    @Test
    void repairingCostsHalfRoundedUp() {
        assertEquals(1, EnchantCosts.repairLevels(0, 0, DEFAULTS));
        assertEquals(13, EnchantCosts.repairLevels(25, 0, DEFAULTS));
        assertEquals(30, EnchantCosts.repairLevels(80, 0, DEFAULTS));
        assertEquals(8, EnchantCosts.repairLevels(25, 1, DEFAULTS));
    }

    @Test
    void grindstoneReturnsAFifthOrATenth() {
        assertEquals(150, EnchantCosts.grindstoneXp(25, null, 30, DEFAULTS));
        assertEquals(75, EnchantCosts.grindstoneXp(25, 3, 30, DEFAULTS));
        assertEquals(60, EnchantCosts.grindstoneXp(40, 2, 30, DEFAULTS)); // boosted: never more than the 2 levels paid
        assertEquals(0, EnchantCosts.grindstoneXp(0, null, 30, DEFAULTS));
    }
}
