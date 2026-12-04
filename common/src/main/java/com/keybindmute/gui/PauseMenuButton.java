package com.keybindmute.gui;

import com.keybindmute.MuteConfig;
import com.keybindmute.MuteManager;
import com.keybindmute.Texts;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jetbrains.annotations.Nullable;

/** The small Keybind Mute button on the pause (Esc) menu. */
public final class PauseMenuButton {
    private static final int SIZE = 20;
    private static final int GAP = 4;
    private static final int MARGIN = 4;

    /**
     * The row the button joins: the icon row (bug report, feedback, player reporting) from 26.2,
     * or the "Give Feedback | Report Bugs" row before that. Found by the buttons' translation keys.
     */
    private static final List<String> ANCHOR_KEYS =
            List.of("menu.reportBugs", "menu.sendFeedback", "menu.feedback", "menu.playerReporting");

    private PauseMenuButton() {
    }

    public static Button create(Screen pauseScreen, int screenWidth, int screenHeight, List<? extends GuiEventListener> widgets) {
        MuteManager.apply();
        List<String> muted = MuteManager.mutedGroupNames();

        // U+2328 KEYBOARD, drawn from Minecraft's built-in Unifont. Yellow while anything is muted.
        Component label = Component.literal("⌨").withStyle(muted.isEmpty() ? ChatFormatting.WHITE : ChatFormatting.YELLOW);
        MutableComponent tooltip = Texts.tr("keybindmute.title").withStyle(ChatFormatting.WHITE).append("\n");
        tooltip.append(muted.isEmpty()
                ? Texts.tr("keybindmute.button.tooltip").withStyle(ChatFormatting.GRAY)
                : Texts.tr("keybindmute.button.tooltip.muted", String.join(", ", muted)).withStyle(ChatFormatting.YELLOW));

        int[] pos = position(screenWidth, screenHeight, widgets);
        Button button = new IconButton(pos[0], pos[1], SIZE, SIZE, Texts.tr("keybindmute.title"), !muted.isEmpty(),
                b -> Screens.open(new MuteScreen(pauseScreen)));
        button.setTooltip(Tooltip.create(tooltip));
        return button;
    }

    private static int[] position(int screenWidth, int screenHeight, List<? extends GuiEventListener> widgets) {
        MuteConfig.Placement placement = MuteConfig.get().buttonPlacement;
        if (placement == MuteConfig.Placement.MENU) {
            AbstractWidget anchor = findAnchor(widgets);
            if (anchor != null) {
                int right = anchor.getX() + anchor.getWidth();
                for (GuiEventListener l : widgets) {
                    if (l instanceof AbstractWidget w && w.visible && w.getY() == anchor.getY()) {
                        right = Math.max(right, w.getX() + w.getWidth());
                    }
                }
                int x = right + GAP;
                int y = anchor.getY() + (anchor.getHeight() - SIZE) / 2;
                if (x + SIZE <= screenWidth - MARGIN) {
                    return new int[] {x, y};
                }
            }
            placement = MuteConfig.Placement.TOP_LEFT;
        }
        boolean left = placement == MuteConfig.Placement.TOP_LEFT || placement == MuteConfig.Placement.BOTTOM_LEFT;
        boolean top = placement == MuteConfig.Placement.TOP_LEFT || placement == MuteConfig.Placement.TOP_RIGHT;
        return new int[] {left ? MARGIN : screenWidth - SIZE - MARGIN, top ? MARGIN : screenHeight - SIZE - MARGIN};
    }

    private static @Nullable AbstractWidget findAnchor(List<? extends GuiEventListener> widgets) {
        for (String key : ANCHOR_KEYS) {
            for (GuiEventListener l : widgets) {
                if (l instanceof AbstractWidget w && w.visible && key.equals(translationKey(w.getMessage()))) {
                    return w;
                }
            }
        }
        return null;
    }

    private static @Nullable String translationKey(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : null;
    }
}
