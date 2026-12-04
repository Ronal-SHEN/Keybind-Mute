package com.keybindmute;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.keybindmute.platform.Platform;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/** Persisted state: which mods are muted and where the pause-menu button sits. */
public final class MuteConfig {
    /** Where the pause-menu button goes. MENU: right after the feedback / bug-report row. */
    public enum Placement {
        MENU, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;

        public Placement next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public String translationKey() {
            return "keybindmute.placement." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static MuteConfig instance;

    /** Ids of muted groups (normally mod ids; "minecraft" for vanilla keys). */
    public Set<String> muted = new LinkedHashSet<>();
    public Placement buttonPlacement = Placement.MENU;

    public static MuteConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static Path file() {
        return Platform.get().configDir().resolve(KeybindMute.MOD_ID + ".json");
    }

    private static MuteConfig load() {
        Path file = file();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                MuteConfig cfg = GSON.fromJson(reader, MuteConfig.class);
                if (cfg != null) {
                    if (cfg.muted == null) {
                        cfg.muted = new LinkedHashSet<>();
                    }
                    if (cfg.buttonPlacement == null) {
                        cfg.buttonPlacement = Placement.MENU;
                    }
                    return cfg;
                }
            } catch (Exception e) {
                KeybindMute.LOGGER.warn("Could not read {}, starting with nothing muted", file, e);
            }
        }
        return new MuteConfig();
    }

    public void save() {
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (Exception e) {
            KeybindMute.LOGGER.warn("Could not save {}", file, e);
        }
    }
}
