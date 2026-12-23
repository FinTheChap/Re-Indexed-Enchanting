package com.astrazoey.indexed;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnchantingTypesTest {

    @Test
    void slotsOfUnlistedGearFollowItsEnchantability() {
        int[][] expected = {{0, 8}, {1, 8}, {10, 13}, {14, 15}, {15, 15}, {22, 19}, {25, 20}, {80, 20}};
        for (int[] e : expected) {
            assertEquals(e[1], EnchantingTypes.automaticSlots(e[0]), "enchantability " + e[0]);
        }
    }
}
