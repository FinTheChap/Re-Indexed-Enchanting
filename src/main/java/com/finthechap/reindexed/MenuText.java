package com.finthechap.reindexed;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;

/** Draws an enchanting table over a chest menu, through its title, with the fonts from tools/make_pack.py. */
final class MenuText {
    private static final Key MENU = Key.key("indexed", "menu");
    /** Widths of the enchanting table letters a to z, including the gap after each. */
    private static final String RUNES = "66366646226465546536666646";
    private static final int WHITE = 0xFFFFFF, DIGIT = 6;
    private final TextComponent.Builder title = Component.text();
    /** The title starts 8 pixels into the menu. */
    private int x = 8;

    MenuText(boolean lapisHint) {
        image(0, '\uE000', 176); // Minecraft's enchanting table
        image(0, '\uE001', 176); // top edge
        image(0, '\uE002', 176); // bottom edge
        image(7, '\uE003', 52); // book and slots
        if (lapisHint) {
            image(26, '\uE004', 14);
        }
    }

    void button(int row, boolean enabled) {
        image(60, (char) ((enabled ? 0xE010 : 0xE020) + row), 108);
    }

    /** The orb, the enchantment names in the enchanting table's letters, and the level you need. Colors are Minecraft's. */
    void offer(int row, boolean enabled, boolean large, String names, int level) {
        image(61, (char) ((large ? 0xE050 : 0xE030) + (enabled ? 0 : 0x10) + row), large ? 15 : 12);
        String number = String.valueOf(level);
        int room = 86 - number.length() * DIGIT, line = 0;
        StringBuilder text = new StringBuilder();
        for (String word : names.split(" ")) {
            if (!text.isEmpty() && width(text + " " + word) > room) {
                runes(row, line++, text.toString(), enabled);
                text.setLength(0);
                if (line == 2) {
                    break;
                }
            }
            text.append(text.isEmpty() ? "" : " ").append(word);
        }
        if (line < 2) {
            runes(row, line, text.toString(), enabled);
        }
        int color = enabled ? 0x80FF20 : 0x407F10;
        text(166 - number.length() * DIGIT, Component.text(number, TextColor.color(color)).shadowColor(ShadowColor.shadowColor(0xFF000000 | (color & 0xFCFCFC) >> 2))
                .font(Key.key("indexed", "level" + row)), number.length() * DIGIT);
    }

    private void runes(int row, int line, String text, boolean enabled) {
        text(80, Component.text(text, TextColor.color(enabled ? 0x685E4A : 0x342F25)).font(Key.key("indexed", "runes" + row + "_" + line)), width(text));
    }

    private static int width(String text) {
        return text.chars().map(c -> c == ' ' ? 4 : RUNES.charAt(c - 'a') - '0').sum();
    }

    private void image(int at, char c, int width) {
        text(at, Component.text(c, TextColor.color(WHITE)).font(MENU), width + 1);
    }

    private void text(int at, Component text, int width) {
        moveTo(at);
        title.append(text);
        x += width;
    }

    /** The font has invisible characters that move the text 1, 2, 4... 256 pixels right (E100) or left (E110). */
    private void moveTo(int target) {
        int distance = target - x;
        StringBuilder moves = new StringBuilder();
        for (int bit = 0; bit < 9; bit++) {
            if ((Math.abs(distance) >> bit & 1) == 1) {
                moves.append((char) ((distance > 0 ? 0xE100 : 0xE110) + bit));
            }
        }
        title.append(Component.text(moves.toString()).font(MENU));
        x = target;
    }

    /** Minecraft's own "Enchant" title goes last, because its width depends on the language. */
    Component build() {
        moveTo(8);
        return title.append(Component.translatable("container.enchant", TextColor.color(0x404040))).build();
    }
}
