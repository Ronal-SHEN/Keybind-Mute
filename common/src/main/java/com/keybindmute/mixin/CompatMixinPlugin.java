package com.keybindmute.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Registers the MaLiLib mixin only when MaLiLib is installed, so nothing is logged when it isn't. */
public final class CompatMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        List<String> mixins = new ArrayList<>();
        if (exists("fi/dy/masa/malilib/hotkeys/KeybindMulti.class")) {
            mixins.add("MalilibKeybindMultiMixin");
        }
        return mixins;
    }

    private static boolean exists(String resource) {
        ClassLoader loader = CompatMixinPlugin.class.getClassLoader();
        try {
            return loader != null && loader.getResource(resource) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
