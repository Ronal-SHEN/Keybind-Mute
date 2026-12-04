package com.keybindmute.mixin;

import com.keybindmute.MuteManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    /** Options are loaded and every mod has registered its key mappings by now. */
    @Inject(method = "<init>", at = @At("TAIL"))
    private void keybindmute$applyOnStart(CallbackInfo ci) {
        MuteManager.apply();
    }

    /** Once more on the first tick, for MaLiLib, which registers its hotkeys after the constructor. */
    @Inject(method = "tick", at = @At("HEAD"))
    private void keybindmute$firstTick(CallbackInfo ci) {
        MuteManager.onClientTick();
        com.keybindmute.dev.SelfTest.tick();
    }
}
