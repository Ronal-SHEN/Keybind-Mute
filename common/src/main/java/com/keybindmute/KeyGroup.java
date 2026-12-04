package com.keybindmute;

import com.keybindmute.compat.MalilibCompat;
import java.util.List;
import net.minecraft.client.KeyMapping;

/** All keybinds of one mod: vanilla key mappings plus, for MaLiLib mods, MaLiLib hotkeys. */
public record KeyGroup(String id, String name, List<KeyMapping> keys, List<MalilibCompat.Hotkey> hotkeys) {
    public int size() {
        return keys.size() + hotkeys.size();
    }
}
