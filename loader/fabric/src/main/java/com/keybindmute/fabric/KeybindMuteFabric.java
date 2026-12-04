package com.keybindmute.fabric;

import com.keybindmute.platform.Platform;
import net.fabricmc.api.ClientModInitializer;

public final class KeybindMuteFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Platform.set(new FabricPlatform());
    }
}
