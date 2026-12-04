package com.keybindmute.neoforge.mixin;

import com.keybindmute.MuteManager;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge's Controls screen, "reset" and options loading call setKeyModifierAndCode, which writes the key
 * directly instead of going through setKey. If that hits a muted mapping, remember the new key and unbind again.
 */
@Mixin(KeyMapping.class)
public abstract class NeoKeyMappingMixin {
    @Inject(method = "setKeyModifierAndCode", at = @At("TAIL"), remap = false)
    private void keybindmute$rebindWhileMuted(KeyModifier modifier, InputConstants.Key key, CallbackInfo ci) {
        KeyMapping self = (KeyMapping) (Object) this;
        if (!MuteManager.isApplying() && MuteManager.isMuted(self)) {
            MuteManager.rememberKey(self, key);
            MuteManager.unbindAgain(self);
        }
    }
}
