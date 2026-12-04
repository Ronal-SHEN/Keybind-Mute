package com.keybindmute.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Version-specific: Minecraft 26.2 moved setScreen from Minecraft to Minecraft.gui. */
public final class Screens {
    private Screens() {
    }

    public static Screen current() {
        return Minecraft.getInstance().gui.screen();
    }

    public static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }
}
