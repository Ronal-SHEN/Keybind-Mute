package com.keybindmute.fabric;

import com.keybindmute.platform.Platform;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.jetbrains.annotations.Nullable;

public final class FabricPlatform implements Platform {
    private static final String NONE = "";
    private final Map<String, String> classOwners = new ConcurrentHashMap<>();
    private Map<String, String> mods;

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public Map<String, String> loadedMods() {
        if (mods == null) {
            Map<String, String> map = new LinkedHashMap<>();
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                map.put(mod.getMetadata().getId(), mod.getMetadata().getName());
            }
            mods = Collections.unmodifiableMap(map);
        }
        return mods;
    }

    @Override
    public @Nullable String modIdOfClass(Class<?> cls) {
        String owner = classOwners.computeIfAbsent(cls.getName(), name -> find(name.replace('.', '/') + ".class"));
        return owner.isEmpty() ? null : owner;
    }

    private static String find(String classFile) {
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            if ("builtin".equals(mod.getMetadata().getType())) {
                continue;
            }
            try {
                if (mod.findPath(classFile).isPresent()) {
                    // Credit jar-in-jar libraries to the mod that ships them.
                    ModContainer top = mod;
                    for (Optional<ModContainer> parent = top.getContainingMod(); parent.isPresent();
                            parent = top.getContainingMod()) {
                        top = parent.get();
                    }
                    return top.getMetadata().getId();
                }
            } catch (Throwable ignored) {
                // A broken container should not stop the search.
            }
        }
        return NONE;
    }
}
