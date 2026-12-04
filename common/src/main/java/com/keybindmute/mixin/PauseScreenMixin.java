package com.keybindmute.mixin;

import com.keybindmute.gui.PauseMenuButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the Keybind Mute button to the pause (Esc) menu, after the bug-report / feedback row. */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void keybindmute$addButton(CallbackInfo ci) {
        PauseScreen self = (PauseScreen) (Object) this;
        if (self.showsPauseMenu()) {
            this.addRenderableWidget(PauseMenuButton.create(self, this.width, this.height, this.children()));
        }
    }
}
