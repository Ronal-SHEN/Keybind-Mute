package com.keybindmute.neoforge;

import com.keybindmute.platform.Platform;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.jetbrains.annotations.Nullable;

public final class NeoForgePlatform implements Platform {
    private Map<String, String> mods;
    private Map<String, String> classOwners;

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public Map<String, String> loadedMods() {
        if (mods == null) {
            Map<String, String> map = new LinkedHashMap<>();
            for (IModInfo mod : ModList.get().getMods()) {
                map.put(mod.getModId(), mod.getDisplayName());
            }
            mods = Collections.unmodifiableMap(map);
        }
        return mods;
    }

    @Override
    public synchronized @Nullable String modIdOfClass(Class<?> cls) {
        if (classOwners == null) {
            classOwners = indexClasses();
        }
        return classOwners.get(cls.getName());
    }

    /** Class name to mod id, from FML's scan of every mod file (the same API across FML versions). */
    private static Map<String, String> indexClasses() {
        Map<String, String> owners = new HashMap<>();
        for (ModFileScanData scan : ModList.get().getAllScanData()) {
            String modId = null;
            for (IModFileInfo file : scan.getIModInfoData()) {
                List<IModInfo> infos = file.getMods();
                if (!infos.isEmpty()) {
                    modId = infos.get(0).getModId();
                    break;
                }
            }
            if (modId == null || modId.equals("minecraft") || modId.equals("neoforge")) {
                continue;
            }
            for (ModFileScanData.ClassData data : scan.getClasses()) {
                owners.putIfAbsent(data.clazz().getClassName(), modId);
            }
        }
        return owners;
    }
}
