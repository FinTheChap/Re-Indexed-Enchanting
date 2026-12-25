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
    /** How much of the item's slots an offer uses. */
    enum Orb {
        SMALL(0xE030, 12), LARGE(0xE050, 15), OVERCHARGED(0xE070, 15);
        private final int character, width;

        Orb(int character, int width) {
            this.character = character;
            this.width = width;
        }
    }

    private final TextComponent.Builder title = Component.text();
    /** The title starts 8 pixels into the menu. */
    private int x = 8;

    private final boolean lapisHint;

    /** Built from pieces of the player's own enchanting table picture: see tools/make_pack.py. */
    MenuText(boolean lapisHint) {
        this.lapisHint = lapisHint;
        for (char c = '\uE200'; c <= '\uE205'; c++) {
            image(0, c, c == '\uE204' ? 175 : 176); // the bottom edge has round corners
        }
        column(0, '\uE210', 2, 51);
        column(48, '\uE212', 2, 4);
        column(6, '\uE220', 4, 13); // item slot
        column(19, '\uE224', 4, 13);
        column(25, '\uE228', 4, 17); // lapis slot
        column(42, '\uE22C', 4, 3);
        image(7, '\uE003', 36); // book
    }

    private void column(int at, char first, int count, int width) {
        for (int i = 0; i < count; i++) {
            image(at, (char) (first + i), width);
        }
    }

    void button(int row, boolean enabled) {
        image(60, (char) ((enabled ? 0xE010 : 0xE020) + row), 108);
    }

    /** The orb, the enchantment names in the enchanting table's letters, and the level you need. Colors are Minecraft's. */
    void offer(int row, boolean enabled, Orb orb, String names, int level) {
        image(61, (char) (orb.character + (enabled ? 0 : 0x10) + row), orb.width);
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

    /** These go last: their width depends on the player's resource pack and language. */
    Component build() {
        if (lapisHint) {
            for (int strip = 0; strip < 6; strip++) {
                image(28 + 2 * strip, (char) (0xE300 + strip), 2);
            }
        }
        moveTo(8);
        return title.append(Component.translatable("container.enchant", TextColor.color(0x404040)).font(Key.key("indexed", "title"))).build();
    }
}
