package com.keybindmute;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Translatable text with the bundled English as fallback. Fabric only loads mod lang files when
 * Fabric API is installed; this mod does not require it, so without it the English strings are used.
 */
public final class Texts {
    private static Map<String, String> english;

    private Texts() {
    }

    public static MutableComponent tr(String key, Object... args) {
        return Component.translatableWithFallback(key, english().getOrDefault(key, key), args);
    }

    private static synchronized Map<String, String> english() {
        if (english == null) {
            try (InputStream in = Texts.class.getResourceAsStream("/assets/keybindmute/lang/en_us.json")) {
                english = in == null ? Map.of()
                        : new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
                                new TypeToken<Map<String, String>>() { }.getType());
            } catch (Exception e) {
                english = Map.of();
            }
        }
        return english;
    }
}
