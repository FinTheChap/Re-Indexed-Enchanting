package com.astrazoey.indexed;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FishingTest {

    @Test
    void baitPowerAddsUpToSix() {
        assertEquals(0, Fishing.power(0, 0, false));
        assertEquals(6, Fishing.power(3, 2, true));
        assertEquals(6, Fishing.power(3, 9, true)); // luck counts for 2 at most
        assertEquals(1, Fishing.power(0, 0, true));
        assertEquals(-1, Fishing.power(0, -1, false)); // Bad Luck
    }

    @Test
    void weatherBoostsSeaLuckUpToEight() {
        assertEquals(0, Fishing.seaLuck(0, false, false));
        assertEquals(2, Fishing.seaLuck(0, true, false));
        assertEquals(4, Fishing.seaLuck(0, true, true));
        assertEquals(7, Fishing.seaLuck(5, false, true));
        assertEquals(8, Fishing.seaLuck(5, true, true));
        assertEquals(20, Fishing.seaLuck(20, true, true));
    }

    @Test
    void bookLevelsRiseWithPower() {
        assertEquals(1, Fishing.minBookLevel(-1));
        assertEquals(2, Fishing.maxBookLevel(-1));
        assertEquals(1, Fishing.minBookLevel(0));
        assertEquals(2, Fishing.maxBookLevel(0));
        assertEquals(3, Fishing.minBookLevel(6));
        assertEquals(5, Fishing.maxBookLevel(6));
    }
}
