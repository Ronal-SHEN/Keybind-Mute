package com.keybindmute;

import com.keybindmute.compat.MalilibCompat;
import com.keybindmute.platform.Platform;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Sorts every keybind into the mod it belongs to. */
public final class KeyGroups {
    public static final String VANILLA = "minecraft";
    public static final String UNKNOWN = "unknown";

    /** Words that show up in keybind names but are never the owning mod's id. */
    private static final Set<String> NOT_MOD_IDS = Set.of(
            "key", "keys", "keybind", "keybinds", "keybinding", "keybindings", "keymapping", "category", "categories",
            "minecraft", "java", "fabric", "fabricloader", "neoforge", "forge", "mixinextras", KeybindMute.MOD_ID);

    private static final Map<KeyMapping, String> CACHE = new WeakHashMap<>();

    private KeyGroups() {
    }

    /** Groups sorted by name, with Minecraft and unattributed keys last. Our own mod is left out. */
    public static List<KeyGroup> collect() {
        Map<String, String> mods = Platform.get().loadedMods();
        Map<String, KeyGroup> groups = new LinkedHashMap<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) {
            for (KeyMapping mapping : mc.options.keyMappings) {
                String id = groupOf(mapping, mods);
                group(groups, id, displayName(id, mods)).keys().add(mapping);
            }
        }
        for (Map.Entry<String, List<MalilibCompat.Hotkey>> e : MalilibCompat.collect().entrySet()) {
            String id = malilibGroupId(e.getKey(), mods);
            String name = mods.getOrDefault(id, e.getKey());
            group(groups, id, name).hotkeys().addAll(e.getValue());
        }
        groups.remove(KeybindMute.MOD_ID);
        List<KeyGroup> list = new ArrayList<>(groups.values());
        list.removeIf(g -> g.size() == 0);
        list.sort(Comparator.<KeyGroup>comparingInt(g -> g.id().equals(UNKNOWN) ? 2 : g.id().equals(VANILLA) ? 1 : 0)
                .thenComparing(g -> g.name().toLowerCase(Locale.ROOT)));
        return list;
    }

    private static KeyGroup group(Map<String, KeyGroup> groups, String id, String name) {
        return groups.computeIfAbsent(id, i -> new KeyGroup(i, name, new ArrayList<>(), new ArrayList<>()));
    }

    public static String displayName(String id, Map<String, String> mods) {
        if (id.equals(VANILLA)) {
            return "Minecraft";
        }
        if (id.equals(UNKNOWN)) {
            return Texts.tr("keybindmute.group.unknown").getString();
        }
        String name = mods.get(id);
        if (name != null) {
            return name;
        }
        return id.isEmpty() ? id : Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }

    static synchronized String groupOf(KeyMapping mapping, Map<String, String> mods) {
        String cached = CACHE.get(mapping);
        if (cached == null) {
            cached = resolve(mapping, mods);
            CACHE.put(mapping, cached);
        }
        return cached;
    }

    private static String resolve(KeyMapping mapping, Map<String, String> mods) {
        Class<?> origin = KeyOrigins.get(mapping);

        // 1. Created by Minecraft itself (Options).
        if (origin != null && origin.getName().startsWith("net.minecraft.")) {
            return VANILLA;
        }

        // 2. The translation key names a loaded mod: "key.axiom.toggle", "litematica.key.menu", ...
        String[] tokens = mapping.getName().toLowerCase(Locale.ROOT).split("[._:/]");
        for (String token : tokens) {
            if (!NOT_MOD_IDS.contains(token) && mods.containsKey(token)) {
                return token;
            }
        }

        // 3. The jar of the class that constructed the mapping.
        if (origin != null) {
            String id = safeModIdOfClass(origin);
            if (id != null && !id.equals("minecraft") && !id.equals("java")) {
                return id;
            }
        }

        // 4. The category's namespace (1.21.9+ categories are namespaced ids).
        String ns = categoryNamespace(mapping);
        if (ns != null && !ns.equals("minecraft")) {
            return ns;
        }

        // 5. Unknown mod: fall back to the name's namespace so its keys still stay together.
        if (tokens.length >= 3 && tokens[0].equals("key") && !tokens[1].isEmpty()) {
            return tokens[1];
        }
        return UNKNOWN;
    }

    private static String safeModIdOfClass(Class<?> cls) {
        try {
            return Platform.get().modIdOfClass(cls);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String categoryNamespace(KeyMapping mapping) {
        try {
            return mapping.getCategory().id().getNamespace();
        } catch (Throwable t) {
            return null;
        }
    }

    static String malilibGroupId(String modName, Map<String, String> mods) {
        for (Map.Entry<String, String> e : mods.entrySet()) {
            if (e.getValue().equalsIgnoreCase(modName)) {
                return e.getKey();
            }
        }
        String normalized = modName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        if (mods.containsKey(normalized)) {
            return normalized;
        }
        return "malilib:" + normalized;
    }
}
