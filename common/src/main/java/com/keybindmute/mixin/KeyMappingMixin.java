package com.keybindmute.mixin;

import com.keybindmute.KeyOrigins;
import com.keybindmute.Texts;
import com.keybindmute.MuteManager;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps a muted mapping's real key visible to saving, the Controls screen and rebinding. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Shadow
    public abstract InputConstants.Key getDefaultKey();

    @Inject(method = "<init>*", at = @At("TAIL"))
    private void keybindmute$recordOrigin(CallbackInfo ci) {
        KeyOrigins.record((KeyMapping) (Object) this);
    }

    /** options.txt always gets the real key, never the temporary "unbound". */
    @Inject(method = "saveString", at = @At("HEAD"), cancellable = true)
    private void keybindmute$saveRealKey(CallbackInfoReturnable<String> cir) {
        KeyMapping self = (KeyMapping) (Object) this;
        if (MuteManager.isMuted(self)) {
            cir.setReturnValue(MuteManager.realKey(self).getName());
        }
    }

    /** Rebinding a muted key (Controls screen, options reload) updates the remembered key; it stays muted. */
    @Inject(method = "setKey", at = @At("HEAD"), cancellable = true)
    private void keybindmute$rebindWhileMuted(InputConstants.Key key, CallbackInfo ci) {
        KeyMapping self = (KeyMapping) (Object) this;
        if (!MuteManager.isApplying() && MuteManager.isMuted(self)) {
            MuteManager.rememberKey(self, key);
            ci.cancel();
        }
    }

    /** Shown in the Controls screen and in mods' "press X" hints. */
    @Inject(method = "getTranslatedKeyMessage", at = @At("HEAD"), cancellable = true)
    private void keybindmute$showMuted(CallbackInfoReturnable<Component> cir) {
        KeyMapping self = (KeyMapping) (Object) this;
        if (MuteManager.isMuted(self)) {
            cir.setReturnValue(Texts.tr("keybindmute.key.muted", MuteManager.realKey(self).getDisplayName())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    @Inject(method = "isDefault", at = @At("HEAD"), cancellable = true)
    private void keybindmute$isDefault(CallbackInfoReturnable<Boolean> cir) {
        KeyMapping self = (KeyMapping) (Object) this;
        if (MuteManager.isMuted(self)) {
            cir.setReturnValue(MuteManager.realKey(self).equals(getDefaultKey()));
        }
    }
}
