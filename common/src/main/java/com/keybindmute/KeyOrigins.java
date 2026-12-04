package com.keybindmute;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import org.jetbrains.annotations.Nullable;

/**
 * Remembers which class constructed each KeyMapping. That class is the most reliable hint of
 * which mod a keybind belongs to, since Fabric and NeoForge keep no such record themselves.
 */
public final class KeyOrigins {
    private static final Map<KeyMapping, Class<?>> ORIGINS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final StackWalker WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    private KeyOrigins() {
    }

    public static void record(KeyMapping mapping) {
        try {
            Class<?> caller = WALKER.walk(frames -> frames
                    .map(StackWalker.StackFrame::getDeclaringClass)
                    .filter(c -> !isPlumbing(c))
                    .findFirst()
                    .orElse(null));
            if (caller != null) {
                ORIGINS.put(mapping, caller);
            }
        } catch (Throwable t) {
            // Never let bookkeeping break keybind construction.
        }
    }

    @Nullable
    public static Class<?> get(KeyMapping mapping) {
        return ORIGINS.get(mapping);
    }

    private static boolean isPlumbing(Class<?> c) {
        String n = c.getName();
        if (n.startsWith("java.") || n.startsWith("jdk.") || n.startsWith("sun.") || n.startsWith("com.sun.")
                || n.startsWith("org.spongepowered.") || n.startsWith("com.llamalad7.")
                || n.startsWith("com.keybindmute.")) {
            return true;
        }
        // KeyMapping's own constructors and vanilla subclasses such as ToggleKeyMapping.
        return n.startsWith("net.minecraft.") && KeyMapping.class.isAssignableFrom(c);
    }
}
