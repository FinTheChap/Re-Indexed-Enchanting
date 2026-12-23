package com.astrazoey.indexed;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MechanicSettingsTest {

    @AfterEach
    void disconnect() {
        MechanicSettings.setSynced(null);
    }

    @Test
    void missingSettingsKeepTheirDefaultsAndNumbersStayInRange() {
        MechanicSettings.setSynced("{\"new_grindstone\":false,\"book_wear_chance\":900,\"anvil_max_cost\":-5}");
        MechanicSettings settings = MechanicSettings.forSide(true);
        assertFalse(settings.new_grindstone);
        assertTrue(settings.new_enchanting_table);
        assertEquals(100, settings.book_wear_chance);
        assertEquals(1, settings.anvil_max_cost);
        assertEquals(10, settings.bookshelf_level_chance);
    }

    @Test
    void theServersSettingsOnlyApplyToTheClientWhileConnected() {
        MechanicSettings server = new MechanicSettings();
        server.new_fishing = false;
        MechanicSettings.setSynced(server.toJson());
        assertFalse(MechanicSettings.forSide(true).new_fishing);
        assertTrue(MechanicSettings.forSide(false).new_fishing);
        MechanicSettings.setSynced(null);
        assertTrue(MechanicSettings.forSide(true).new_fishing);
    }
}
