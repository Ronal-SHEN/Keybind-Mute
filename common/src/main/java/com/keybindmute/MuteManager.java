package com.keybindmute;

import com.keybindmute.compat.MalilibCompat;
import com.keybindmute.mixin.KeyMappingAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Mutes a key mapping by unbinding it in memory only. The real key is kept here, and
 * {@code KeyMappingMixin} makes saving, the Controls screen and rebinding all use it,
 * so options.txt never sees the temporary "unbound" state.
 * <p>
 * Unbinding (rather than just swallowing presses) also frees the key for other mods:
 * vanilla and NeoForge only dispatch a key to the mappings that are bound to it.
 */
public final class MuteManager {
    private static final Map<KeyMapping, InputConstants.Key> SAVED = new IdentityHashMap<>();
    private static boolean applying;
    private static boolean firstTickDone;
    private static List<KeyGroup> lastGroups = List.of();

    private MuteManager() {
    }

    public static boolean isMuted(KeyMapping mapping) {
        return SAVED.containsKey(mapping);
    }

    /** The key the player bound, whether or not the mapping is muted right now. */
    public static InputConstants.Key realKey(KeyMapping mapping) {
        InputConstants.Key saved = SAVED.get(mapping);
        return saved != null ? saved : ((KeyMappingAccessor) mapping).keybindmute$getKey();
    }

    /** True while this class itself is changing keys, so the setKey hook lets the change through. */
    public static boolean isApplying() {
        return applying;
    }

    /** Something else (options load, Controls screen, reset) set the key of a muted mapping: remember it. */
    public static void rememberKey(KeyMapping mapping, InputConstants.Key key) {
        SAVED.put(mapping, key);
    }

    /** The groups found by the last {@link #apply()}. */
    public static List<KeyGroup> groups() {
        return lastGroups;
    }

    /** Unbinds a muted mapping again after something wrote its key field directly. */
    public static void unbindAgain(KeyMapping mapping) {
        applying = true;
        try {
            mapping.setKey(InputConstants.UNKNOWN);
        } finally {
            applying = false;
        }
        KeyMapping.resetMapping();
    }

    public static boolean isGroupMuted(String groupId) {
        return MuteConfig.get().muted.contains(groupId);
    }

    public static void setGroupMuted(String groupId, boolean muted) {
        MuteConfig cfg = MuteConfig.get();
        boolean changed = muted ? cfg.muted.add(groupId) : cfg.muted.remove(groupId);
        if (changed) {
            cfg.save();
            apply();
        }
    }

    public static void unmuteAll() {
        MuteConfig cfg = MuteConfig.get();
        if (!cfg.muted.isEmpty()) {
            cfg.muted.clear();
            cfg.save();
            apply();
        }
    }

    /** Number of groups that are muted and actually present this session. */
    public static int mutedGroupCount() {
        Set<String> muted = MuteConfig.get().muted;
        int n = 0;
        for (KeyGroup g : lastGroups) {
            if (muted.contains(g.id())) {
                n++;
            }
        }
        return n;
    }

    public static List<String> mutedGroupNames() {
        Set<String> muted = MuteConfig.get().muted;
        List<String> names = new ArrayList<>();
        for (KeyGroup g : lastGroups) {
            if (muted.contains(g.id())) {
                names.add(g.name());
            }
        }
        return names;
    }

    /** Runs once on the first client tick, when every mod (MaLiLib ones included) has registered its keys. */
    public static void onClientTick() {
        if (!firstTickDone) {
            firstTickDone = true;
            apply();
        }
    }

    /**
     * Brings every key mapping and MaLiLib hotkey in line with the config. Cheap and idempotent, so it is
     * also called whenever the pause menu opens, to catch keybinds that mods add late.
     */
    public static List<KeyGroup> apply() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) {
            return List.of();
        }
        List<KeyGroup> groups;
        try {
            groups = KeyGroups.collect();
        } catch (Throwable t) {
            KeybindMute.LOGGER.error("Could not sort keybinds by mod", t);
            return lastGroups;
        }
        Set<String> muted = MuteConfig.get().muted;
        boolean changed = false;
        List<Object> mutedHotkeys = new ArrayList<>();
        applying = true;
        try {
            for (KeyGroup group : groups) {
                boolean mute = muted.contains(group.id());
                for (KeyMapping mapping : group.keys()) {
                    changed |= mute ? mute(mapping) : unmute(mapping);
                }
                if (mute) {
                    group.hotkeys().forEach(h -> mutedHotkeys.add(h.keybind()));
                }
            }
        } finally {
            applying = false;
        }
        if (changed) {
            KeyMapping.resetMapping();
        }
        MalilibCompat.setMuted(mutedHotkeys);
        lastGroups = groups;
        return groups;
    }

    private static boolean mute(KeyMapping mapping) {
        if (SAVED.containsKey(mapping)) {
            return false;
        }
        InputConstants.Key key = ((KeyMappingAccessor) mapping).keybindmute$getKey();
        SAVED.put(mapping, key);
        if (key.equals(InputConstants.UNKNOWN)) {
            return false;
        }
        mapping.setKey(InputConstants.UNKNOWN);
        // Release it if it was held, and drop queued presses.
        mapping.setDown(false);
        while (mapping.consumeClick()) {
            // drain
        }
        return true;
    }

    private static boolean unmute(KeyMapping mapping) {
        InputConstants.Key key = SAVED.remove(mapping);
        if (key == null) {
            return false;
        }
        mapping.setKey(key);
        return true;
    }

    /** Which other groups currently use each bound key, for conflict counts in the screen. */
    public static Map<InputConstants.Key, List<String>> activeKeyOwners(List<KeyGroup> groups) {
        Map<InputConstants.Key, List<String>> owners = new HashMap<>();
        for (KeyGroup group : groups) {
            for (KeyMapping mapping : group.keys()) {
                InputConstants.Key key = ((KeyMappingAccessor) mapping).keybindmute$getKey();
                if (!key.equals(InputConstants.UNKNOWN)) {
                    owners.computeIfAbsent(key, k -> new ArrayList<>()).add(group.id());
                }
            }
        }
        return owners;
    }
}
