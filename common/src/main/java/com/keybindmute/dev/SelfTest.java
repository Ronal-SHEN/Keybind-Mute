package com.keybindmute.dev;

import com.keybindmute.KeyGroup;
import com.keybindmute.KeybindMute;
import com.keybindmute.MuteConfig;
import com.keybindmute.MuteManager;
import com.keybindmute.gui.MuteScreen;
import com.keybindmute.gui.Screens;
import com.keybindmute.mixin.KeyMappingAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;

/**
 * Development check, run only with -Dkeybindmute.selftest=true (or =exit to quit afterwards,
 * or =shot to also screenshot the pause menu and the mute screen into run/screenshots, then quit).
 * Mutes vanilla keys, checks saving and rebinding, builds both GUIs, then restores everything.
 */
public final class SelfTest {
    private static final String MODE = System.getProperty("keybindmute.selftest", "");
    private static int ticks;
    private static boolean done;

    private SelfTest() {
    }

    private static int shotTick = -1;
    private static net.minecraft.client.gui.screens.Screen pause;

    public static void tick() {
        if (MODE.isEmpty() || MODE.equals("false")) {
            return;
        }
        if (done) {
            if (MODE.equals("shot")) {
                shots();
            }
            return;
        }
        if (++ticks < 40) {
            return;
        }
        done = true;
        List<String> failures = new ArrayList<>();
        try {
            run(failures);
        } catch (Throwable t) {
            KeybindMute.LOGGER.error("[selftest] crashed", t);
            failures.add("exception: " + t);
        }
        if (failures.isEmpty()) {
            KeybindMute.LOGGER.info("[selftest] PASS");
        } else {
            KeybindMute.LOGGER.error("[selftest] FAIL {}", failures);
        }
        if (MODE.equals("exit")) {
            Minecraft.getInstance().stop();
        }
        shotTick = ticks;
    }

    private static int inWorldTick = -1;

    /** Creates a fresh world, then screenshots the real pause menu and the mute screen. */
    private static void shots() {
        Minecraft mc = Minecraft.getInstance();
        int t = ++ticks - shotTick;
        if (t == 1) {
            net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, () -> { });
            return;
        }
        if (inWorldTick < 0) {
            net.minecraft.client.gui.screens.Screen current = Screens.current();
            if (t % 40 == 0 && current instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen) {
                try {
                    java.lang.reflect.Method create = current.getClass().getDeclaredMethod("onCreate");
                    create.setAccessible(true);
                    create.invoke(current);
                } catch (Throwable e) {
                    KeybindMute.LOGGER.error("[selftest] could not create a world", e);
                }
            }
            if (mc.player != null && mc.level != null) {
                inWorldTick = t;
            } else if (t > 6000) {
                KeybindMute.LOGGER.error("[selftest] FAIL no world after 5 minutes");
                mc.stop();
            }
            return;
        }
        int w = t - inWorldTick;
        if (w == 100) {
            MuteManager.setGroupMuted("minecraft", true);
            pause = new net.minecraft.client.gui.screens.PauseScreen(true);
            Screens.open(pause);
        } else if (w == 130) {
            screenshot(mc);
        } else if (w == 131) {
            Screens.open(new MuteScreen(pause));
        } else if (w == 160) {
            screenshot(mc);
        } else if (w == 240) {
            MuteManager.unmuteAll();
            mc.stop();
        }
    }

    private static void screenshot(Minecraft mc) {
        try {
            // Minecraft.getMainRenderTarget() up to 26.1, GameRenderer.mainRenderTarget() from 26.2.
            for (Object owner : new Object[] {mc, mc.gameRenderer}) {
            for (java.lang.reflect.Method m : owner.getClass().getMethods()) {
                if (m.getParameterCount() == 0
                        && com.mojang.blaze3d.pipeline.RenderTarget.class.isAssignableFrom(m.getReturnType())) {
                    KeybindMute.LOGGER.info("[selftest] taking screenshot via {}", m.getName());
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory,
                            (com.mojang.blaze3d.pipeline.RenderTarget) m.invoke(owner),
                            msg -> KeybindMute.LOGGER.info("[selftest] {}", msg.getString()));
                    return;
                }
            }
            }
            KeybindMute.LOGGER.error("[selftest] no render target accessor found");
        } catch (Throwable t) {
            KeybindMute.LOGGER.error("[selftest] screenshot failed", t);
        }
    }

    private static void check(List<String> failures, boolean ok, String what) {
        KeybindMute.LOGGER.info("[selftest] {} {}", ok ? "ok  " : "FAIL", what);
        if (!ok) {
            failures.add(what);
        }
    }

    private static void run(List<String> failures) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        MuteConfig.get().muted.clear();
        List<KeyGroup> groups = MuteManager.apply();
        for (KeyGroup g : groups) {
            KeybindMute.LOGGER.info("[selftest] group {} ({}) keys={} malilib={}", g.id(), g.name(), g.keys().size(), g.hotkeys().size());
        }
        check(failures, groups.stream().anyMatch(g -> g.id().equals("minecraft") && g.keys().size() > 20), "vanilla keys grouped as minecraft");

        com.keybindmute.platform.Platform platform = com.keybindmute.platform.Platform.get();
        check(failures, !(platform instanceof com.keybindmute.platform.Platform.Fallback), "loader platform installed: " + platform.getClass().getSimpleName());
        check(failures, "keybindmute".equals(platform.modIdOfClass(SelfTest.class)), "class->mod lookup: " + platform.modIdOfClass(SelfTest.class));
        check(failures, platform.loadedMods().containsKey("minecraft"), "mod list has " + platform.loadedMods().size() + " mods");

        // Forces PauseScreen to load, so a broken PauseScreen mixin fails here.
        Class.forName("net.minecraft.client.gui.screens.PauseScreen");

        KeyMapping up = mc.options.keyUp;
        InputConstants.Key original = ((KeyMappingAccessor) up).keybindmute$getKey();
        check(failures, !original.equals(InputConstants.UNKNOWN), "keyUp is bound: " + original.getName());

        MuteManager.setGroupMuted("minecraft", true);
        check(failures, MuteManager.isMuted(up), "keyUp muted");
        check(failures, ((KeyMappingAccessor) up).keybindmute$getKey().equals(InputConstants.UNKNOWN), "muted keyUp is unbound in memory");
        check(failures, up.saveString().equals(original.getName()), "saveString keeps the real key: " + up.saveString());
        check(failures, up.getTranslatedKeyMessage().getString().contains(original.getDisplayName().getString()), "label shows the real key: " + up.getTranslatedKeyMessage().getString());
        check(failures, MuteManager.mutedGroupNames().contains("Minecraft"), "muted names: " + MuteManager.mutedGroupNames());

        InputConstants.Key other = InputConstants.getKey("key.keyboard.i");
        up.setKey(other);
        check(failures, ((KeyMappingAccessor) up).keybindmute$getKey().equals(InputConstants.UNKNOWN), "rebinding while muted stays unbound");
        check(failures, MuteManager.realKey(up).equals(other), "rebinding while muted is remembered");
        up.setKey(original);

        mc.options.save();
        String saved = java.nio.file.Files.readString(mc.gameDirectory.toPath().resolve("options.txt"));
        check(failures, saved.contains("key_key.forward:" + original.getName()), "options.txt has the real forward key");

        Button button = com.keybindmute.gui.PauseMenuButton.create(null, 427, 240, List.of());
        check(failures, button.getX() == 4 && button.getY() == 4, "pause button falls back to top left without an anchor row");

        MuteScreen screen = new MuteScreen(null);
        Screens.open(screen);
        check(failures, screen.children().size() > 5, "mute screen built " + screen.children().size() + " widgets");

        MuteManager.unmuteAll();
        check(failures, !MuteManager.isMuted(up), "keyUp unmuted");
        check(failures, ((KeyMappingAccessor) up).keybindmute$getKey().equals(original), "keyUp restored to " + original.getName());

        if (MODE.equals("true")) {
            // Leave something muted on screen for a manual look.
            MuteManager.setGroupMuted("minecraft", true);
            Screens.open(new MuteScreen(null));
        }
    }
}
