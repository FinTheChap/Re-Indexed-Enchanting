package com.astrazoey.indexed;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BiomeVillagersTest {

    @Test
    void untaggedBiomesGoByTemperature() {
        float[] temperatures = {-0.5F, 0.15F, 0.25F, 0.35F, 0.8F, 1.2F, 2};
        String[] types = {"snow", "taiga", "taiga", "plains", "plains", "savanna", "desert"};
        for (int i = 0; i < types.length; i++) {
            assertEquals(types[i], BiomeVillagers.byTemperature(temperatures[i]).identifier().getPath(), "at " + temperatures[i]);
        }
    }
}
