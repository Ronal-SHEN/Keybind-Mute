package com.keybindmute.compat;

import com.keybindmute.KeybindMute;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * MaLiLib (Litematica, MiniHUD, Tweakeroo, ...) runs its own hotkey system next to vanilla keybinds.
 * This reads its hotkey list by reflection, so there is no compile-time dependency, and the
 * {@code MalilibKeybindMultiMixin} asks {@link #isMuted} before any MaLiLib hotkey fires.
 */
public final class MalilibCompat {
    private static final String INPUT_HANDLER = "fi.dy.masa.malilib.event.InputEventHandler";

    /** One MaLiLib hotkey: the KeybindMulti object, its config name and its keys as shown by MaLiLib. */
    public record Hotkey(Object keybind, String name, String keys) {
    }

    private static Boolean present;
    private static boolean warned;
    private static volatile Set<Object> muted = Collections.emptySet();

    private MalilibCompat() {
    }

    public static boolean isPresent() {
        if (present == null) {
            try {
                Class.forName(INPUT_HANDLER, false, MalilibCompat.class.getClassLoader());
                present = true;
            } catch (Throwable t) {
                present = false;
            }
        }
        return present;
    }

    public static boolean isMuted(Object keybind) {
        return muted.contains(keybind);
    }

    public static void setMuted(java.util.Collection<Object> keybinds) {
        Set<Object> set = Collections.newSetFromMap(new IdentityHashMap<>());
        set.addAll(keybinds);
        muted = set;
    }

    /** MaLiLib mod name (as the mod reports it, e.g. "Litematica") to its hotkeys. */
    public static Map<String, List<Hotkey>> collect() {
        Map<String, List<Hotkey>> out = new LinkedHashMap<>();
        if (!isPresent()) {
            return out;
        }
        try {
            Class<?> handler = Class.forName(INPUT_HANDLER, true, MalilibCompat.class.getClassLoader());
            Object manager = handler.getMethod("getKeybindManager").invoke(null);
            List<?> categories = (List<?>) call(manager, "getKeybindCategories");
            for (Object category : new ArrayList<>(categories)) {
                String modName = String.valueOf(call(category, "getModName"));
                List<?> hotkeys = (List<?>) call(category, "getHotkeys");
                List<Hotkey> list = out.computeIfAbsent(modName, k -> new ArrayList<>());
                for (Object hotkey : hotkeys) {
                    Object keybind = call(hotkey, "getKeybind");
                    if (keybind == null) {
                        continue;
                    }
                    String name = String.valueOf(call(hotkey, "getName"));
                    String keys = String.valueOf(call(keybind, "getKeysDisplayString"));
                    list.add(new Hotkey(keybind, name, keys));
                }
            }
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                KeybindMute.LOGGER.warn("Could not read MaLiLib hotkeys; MaLiLib mods can't be muted", t);
            }
        }
        return out;
    }

    private static Object call(Object target, String name) throws ReflectiveOperationException {
        Method m = findMethod(target.getClass(), name);
        if (m == null) {
            throw new NoSuchMethodException(target.getClass().getName() + "#" + name);
        }
        return m.invoke(target);
    }

    private static Method findMethod(Class<?> cls, String name) {
        // Prefer the method as declared on a public interface or superclass: the runtime class may be non-public.
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) {
                Method m = findMethod(i, name);
                if (m != null) {
                    return m;
                }
            }
            try {
                Method m = c.getDeclaredMethod(name);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException | RuntimeException ignored) {
                // keep looking
            }
        }
        return null;
    }
}
