package com.finthechap.reindexed;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;

/** Draws the menu's background and text through its title, with the fonts from tools/make_pack.py. */
final class MenuText {
    private static final Key MENU = Key.key("indexed", "menu");
    /** Width of the characters from space to ~ in Minecraft's font, including the gap after each. */
    private static final String WIDTHS = "42466662444626266666666666225656766666666466666666666666666464663666665662653666666646666664247";
    private final TextComponent.Builder title = Component.text();
    /** The title starts 8 pixels into the menu. */
    private int x = 8;

    MenuText() {
        glyph(0, '\uE000', 176);
    }

    void bar(int row, boolean enabled) {
        glyph(62, (char) ((enabled ? 0xE010 : 0xE020) + row), 108);
    }

    private void glyph(int at, char c, int width) {
        moveTo(at);
        title.append(Component.text(c, TextColor.color(0xFFFFFF)).font(MENU));
        x += width + 1;
    }

    /** @param line 0 to 5, two lines per button */
    void text(int at, int line, String text, int color) {
        moveTo(at);
        title.append(Component.text(text, TextColor.color(color)).font(Key.key("indexed", "line" + line)));
        x += width(text);
    }

    static int width(String text) {
        return text.chars().map(c -> WIDTHS.charAt(c - ' ') - '0').sum();
    }

    static String fit(String text, int width) {
        if (width(text) <= width) {
            return text;
        }
        while (width(text + "...") > width) {
            text = text.substring(0, text.length() - 1);
        }
        return text.strip() + "...";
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

    Component build() {
        return title.build();
    }
}
