package com.keybindmute.mixin;

import com.keybindmute.compat.MalilibCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MaLiLib hotkeys (Litematica, MiniHUD, Tweakeroo, ...) bypass vanilla key mappings. A muted one reports
 * "not pressed", so its action never fires and MaLiLib no longer swallows the key: other mods get it.
 * Only applied when MaLiLib is installed.
 */
@Pseudo
@Mixin(targets = "fi.dy.masa.malilib.hotkeys.KeybindMulti", remap = false)
public abstract class MalilibKeybindMultiMixin {
    @Inject(method = {"updateIsPressed", "isPressed", "isKeybindHeld"}, at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void keybindmute$mute(CallbackInfoReturnable<Boolean> cir) {
        if (MalilibCompat.isMuted(this)) {
            cir.setReturnValue(false);
        }
    }
}
