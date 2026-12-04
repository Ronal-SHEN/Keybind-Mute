package com.keybindmute.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Version-specific (26.1+): a vanilla button that draws {@link MuteIcon} instead of a text label. */
public class IconButton extends Button {
    private final boolean muted;

    public IconButton(int x, int y, int width, int height, Component narration, boolean muted, OnPress onPress) {
        super(x, y, width, height, narration, onPress, DEFAULT_NARRATION);
        this.muted = muted;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        extractDefaultSprite(graphics);
        MuteIcon.draw(graphics::fill, getX(), getY(), getWidth(), getHeight(), muted);
    }
}
