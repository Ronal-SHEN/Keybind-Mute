package com.keybindmute.gui;

/**
 * The pause-menu icon, drawn as filled rectangles so it needs no texture (Fabric only loads mod
 * textures when Fabric API is installed, and this mod does not require it).
 * A small keyboard; with a red slash across it while any mod is muted.
 */
public final class MuteIcon {
    /** Same signature as GuiGraphics#fill / GuiGraphicsExtractor#fill. */
    @FunctionalInterface
    public interface Filler {
        void fill(int x1, int y1, int x2, int y2, int argb);
    }

    private static final String[] KEYBOARD = {
            "###############",
            "#.............#",
            "#.k.k.k.k.k.k.#",
            "#.............#",
            "#..k.k.k.k.k..#",
            "#.............#",
            "#...kkkkkkk...#",
            "#.............#",
            "###############",
    };
    private static final int FRAME = 0xFF1E1E1E;
    private static final int BODY = 0xFFE6E6E6;
    private static final int KEY = 0xFF4A4A4A;
    private static final int SLASH = 0xFFE23B3B;
    private static final int SLASH_EDGE = 0xFF5A0F0F;

    private MuteIcon() {
    }

    public static void draw(Filler g, int x, int y, int width, int height, boolean muted) {
        int ox = x + (width - KEYBOARD[0].length()) / 2;
        int oy = y + (height - KEYBOARD.length) / 2;
        for (int row = 0; row < KEYBOARD.length; row++) {
            String line = KEYBOARD[row];
            int col = 0;
            while (col < line.length()) {
                char c = line.charAt(col);
                int end = col;
                while (end < line.length() && line.charAt(end) == c) {
                    end++;
                }
                int color = c == '#' ? FRAME : c == 'k' ? KEY : BODY;
                g.fill(ox + col, oy + row, ox + end, oy + row + 1, color);
                col = end;
            }
        }
        if (muted) {
            // 2px red diagonal with a dark edge, bottom-left to top-right over a 14x14 square.
            int sx = x + (width - 14) / 2;
            int sy = y + (height - 14) / 2;
            for (int i = 0; i < 14; i++) {
                int px = sx + i;
                int py = sy + 13 - i;
                g.fill(px, py - 1, px + 1, py, SLASH_EDGE);
                g.fill(px, py, px + 2, py + 1, SLASH);
                g.fill(px + 2, py, px + 3, py + 1, SLASH_EDGE);
            }
        }
    }
}
