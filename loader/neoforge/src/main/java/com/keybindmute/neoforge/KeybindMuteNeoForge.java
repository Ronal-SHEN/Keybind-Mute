package com.keybindmute.neoforge;

import com.keybindmute.KeybindMute;
import com.keybindmute.gui.MuteScreen;
import com.keybindmute.platform.Platform;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = KeybindMute.MOD_ID, dist = Dist.CLIENT)
public final class KeybindMuteNeoForge {
    public KeybindMuteNeoForge(ModContainer container) {
        Platform.set(new NeoForgePlatform());
        // "Config" button in the Mods list opens the same screen as the pause-menu button.
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new MuteScreen(parent));
    }
}
