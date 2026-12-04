package com.keybindmute.platform;

import java.nio.file.Path;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/** The few things that need loader APIs. Implemented once per loader and installed by its entrypoint. */
public interface Platform {
    Path configDir();

    /** Every loaded mod: id to display name. */
    Map<String, String> loadedMods();

    /** The id of the (top-level) mod whose jar contains {@code cls}, or null if unknown. */
    @Nullable
    String modIdOfClass(Class<?> cls);

    static Platform get() {
        Platform p = Holder.instance;
        if (p == null) {
            p = Holder.load();
        }
        return p;
    }

    static void set(Platform platform) {
        Holder.instance = platform;
    }

    final class Holder {
        private static volatile Platform instance;

        private static synchronized Platform load() {
            if (instance == null) {
                try {
                    instance = java.util.ServiceLoader.load(Platform.class, Platform.class.getClassLoader())
                            .findFirst().orElse(null);
                } catch (Throwable ignored) {
                    // fall through
                }
            }
            return instance != null ? instance : new Fallback();
        }

        private Holder() {
        }
    }

    /** Used only if something runs before the loader entrypoint. */
    final class Fallback implements Platform {
        @Override
        public Path configDir() {
            return Path.of("config");
        }

        @Override
        public Map<String, String> loadedMods() {
            return Map.of();
        }

        @Override
        public @Nullable String modIdOfClass(Class<?> cls) {
            return null;
        }
    }
}
