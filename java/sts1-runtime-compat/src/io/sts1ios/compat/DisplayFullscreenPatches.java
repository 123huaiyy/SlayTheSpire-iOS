package io.sts1ios.compat;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.MathUtils;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch2;
import com.evacipated.cardcrawl.modthespire.lib.SpireReturn;
import com.megacrit.cardcrawl.core.DisplayConfig;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.screens.DisplayOption;
import com.megacrit.cardcrawl.screens.options.DropdownMenu;
import com.megacrit.cardcrawl.screens.options.OptionsPanel;

import java.lang.reflect.Constructor;
import java.util.ArrayList;

/**
 * Adapts desktop aspect-ratio assumptions (16:9 forced DisplayConfig + narrow/tall letterbox bars)
 * to iPhone (19.5:9 / 21:9), iPad (4:3), and unfolded displays cleanly without ugly borders.
 */
public final class DisplayFullscreenPatches {
    private DisplayFullscreenPatches() {}

    /**
     * Pure helper to recompute StS1 display scale and letterbox fields from native backbuffer dimensions.
     */
    public static void applyResponsiveMetrics(int backbufferW, int backbufferH, boolean fullscreen) {
        if (backbufferW <= 0 || backbufferH <= 0) {
            return;
        }
        Settings.M_W = backbufferW;
        Settings.M_H = backbufferH;
        Settings.WIDTH = backbufferW;
        Settings.HEIGHT = backbufferH;
        Settings.SAVED_WIDTH = backbufferW;
        Settings.SAVED_HEIGHT = backbufferH;
        Settings.IS_FULLSCREEN = fullscreen;
        Settings.IS_W_FULLSCREEN = fullscreen;

        if (!fullscreen) {
            return;
        }

        float aspect = (float) backbufferW / (float) backbufferH;

        // Disable hard black letterbox margins; adapt UI scale to whichever dimension is tighter.
        Settings.isLetterbox = false;
        Settings.HORIZ_LETTERBOX_AMT = 0;
        Settings.VERT_LETTERBOX_AMT = 0;
        Settings.LETTERBOX_OFFSET_Y = 0.0f;

        if (aspect < 1.50f) {
            // 4:3 iPad or nearly square unfolded foldable: fit cleanly to width, avoid overly tiny Y offsets.
            Settings.isFourByThree = true;
            Settings.isSixteenByTen = false;
            Settings.isTwoSixteen = false;
            Settings.scale = backbufferW / 1920.0f;
            Settings.xScale = Settings.scale;
            Settings.renderScale = Settings.scale;
            Settings.yScale = backbufferH / 1080.0f;
            Settings.FOUR_BY_THREE_OFFSET_Y = 0.0f;
        } else if (aspect > 1.85f) {
            // Modern iPhone notch / Dynamic Island wide landscape: scale primarily from height so hand & potions fit.
            Settings.isFourByThree = false;
            Settings.isSixteenByTen = false;
            Settings.isTwoSixteen = aspect > 2.0f;
            Settings.yScale = backbufferH / 1080.0f;
            Settings.scale = Settings.yScale;
            Settings.xScale = backbufferW / 1920.0f;
            Settings.renderScale = Settings.yScale;
            Settings.FOUR_BY_THREE_OFFSET_Y = 0.0f;
        } else {
            // Classic 16:9 / 16:10
            Settings.isFourByThree = false;
            Settings.isSixteenByTen = (aspect > 1.55f && aspect < 1.65f);
            Settings.isTwoSixteen = false;
            Settings.scale = backbufferW / 1920.0f;
            Settings.xScale = Settings.scale;
            Settings.yScale = backbufferH / 1080.0f;
            Settings.renderScale = Settings.scale;
            Settings.FOUR_BY_THREE_OFFSET_Y = 0.0f;
        }

        Settings.SCROLL_SPEED = 75.0f * Settings.scale;
        Settings.MAP_SCROLL_SPEED = 75.0f * Settings.scale;
        Settings.DEFAULT_SCROLL_LIMIT = 50.0f * Settings.yScale;
        Settings.MAP_DST_Y = 150.0f * Settings.scale;
        Settings.CLICK_DIST_THRESHOLD = 30.0f * Settings.scale;
        Settings.CARD_DROP_END_Y = Settings.HEIGHT * 0.81f;
        Settings.POTION_W = 64.0f * Settings.scale;
        Settings.POTION_Y = Settings.HEIGHT - 42.0f * Settings.scale;
        Settings.OPTION_Y = Settings.HEIGHT / 2.0f - 32.0f * Settings.yScale;
        Settings.EVENT_Y = Settings.HEIGHT / 2.0f - 128.0f * Settings.scale;
        Settings.CARD_VIEW_PAD_X = 40.0f * Settings.scale;
        Settings.CARD_VIEW_PAD_Y = 40.0f * Settings.scale;
        Settings.HOVER_BUTTON_RISE_AMOUNT = 8.0f * Settings.scale;
        Settings.CARD_SNAP_THRESHOLD = 1.0f * Settings.scale;
        Settings.UI_SNAP_THRESHOLD = 1.0f * Settings.scale;
    }

    private static volatile Constructor<DisplayConfig> displayConfigCtor;

    /**
     * Constructs a real DisplayConfig via reflection because its 6-arg constructor is private in desktop-1.0.jar.
     */
    public static DisplayConfig createDisplayConfig(int w, int h, int fps) {
        try {
            Constructor<DisplayConfig> ctor = displayConfigCtor;
            if (ctor == null) {
                ctor = DisplayConfig.class.getDeclaredConstructor(
                        int.class, int.class, int.class, boolean.class, boolean.class, boolean.class);
                ctor.setAccessible(true);
                displayConfigCtor = ctor;
            }
            return ctor.newInstance(w, h, fps, true, true, true);
        } catch (Throwable t) {
            System.err.println("[StS1Compat] Failed to instantiate DisplayConfig via reflection: " + t);
            return null;
        }
    }

    @SpirePatch2(
            clz = DisplayConfig.class,
            method = "readConfig",
            optional = true
    )
    public static class LiveDisplayConfigPatch {
        public static SpireReturn<DisplayConfig> Prefix() {
            if (Gdx.graphics == null) {
                return SpireReturn.Continue();
            }
            int w = Math.max(640, Gdx.graphics.getWidth());
            int h = Math.max(480, Gdx.graphics.getHeight());
            int fps = StS1CompatMod.readIntProp("sts1.fps.limit", 60, 15, 120);
            DisplayConfig cfg = createDisplayConfig(w, h, fps);
            return cfg != null ? SpireReturn.Return(cfg) : SpireReturn.Continue();
        }
    }

    @SpirePatch2(
            clz = Settings.class,
            method = "initializeDisplay"
    )
    public static class FullscreenSettingsPatch {
        public static void Postfix() {
            if (Gdx.graphics == null) {
                return;
            }
            int w = Gdx.graphics.getWidth();
            int h = Gdx.graphics.getHeight();
            boolean fullscreen = StS1CompatMod.isFullscreenEnabled();
            if (fullscreen && w > 0 && h > 0) {
                applyResponsiveMetrics(w, h, true);
                MathUtils.round(1.0f); // ensure MathUtils linked cleanly
                System.out.println("[StS1Compat] Display calibrated: " + w + "x" + h
                        + " scale=" + Settings.scale + " xScale=" + Settings.xScale + " yScale=" + Settings.yScale);
            }
        }
    }

    /**
     * Ensures OptionsPanel resolution list always contains the live device screen resolution so
     * DropdownMenu initializes selectionBox cleanly on iPhone/iPad displays outside desktop 16:9 whitelists.
     */
    public static ArrayList<DisplayOption> ensureLiveDisplayOptions(
            ArrayList<DisplayOption> options, int liveW, int liveH) {
        if (options == null) {
            options = new ArrayList<>();
        }
        int targetW = liveW > 0 ? liveW : Math.max(640, Settings.WIDTH);
        int targetH = liveH > 0 ? liveH : Math.max(480, Settings.HEIGHT);
        boolean found = false;
        for (DisplayOption opt : options) {
            if (opt != null && opt.width == targetW && opt.height == targetH) {
                found = true;
                break;
            }
        }
        if (!found) {
            options.add(0, new DisplayOption(targetW, targetH, true));
        }
        return options;
    }

    private static void injectCurrentDeviceOption(ArrayList<DisplayOption> list) {
        if (list == null) {
            return;
        }
        int w = Gdx.graphics != null && Gdx.graphics.getWidth() > 0 ? Gdx.graphics.getWidth() : Settings.WIDTH;
        int h = Gdx.graphics != null && Gdx.graphics.getHeight() > 0 ? Gdx.graphics.getHeight() : Settings.HEIGHT;
        ensureLiveDisplayOptions(list, w, h);
    }

    @SpirePatch2(
            clz = OptionsPanel.class,
            method = "getFullScreenOnlyResolutions",
            optional = true
    )
    public static class FullscreenResolutionsPatch {
        public static void Postfix(ArrayList<DisplayOption> __result) {
            injectCurrentDeviceOption(__result);
        }
    }

    @SpirePatch2(
            clz = OptionsPanel.class,
            method = "getBfsOnlyResolutions",
            optional = true
    )
    public static class BfsResolutionsPatch {
        public static void Postfix(ArrayList<DisplayOption> __result) {
            injectCurrentDeviceOption(__result);
        }
    }

    @SpirePatch2(
            clz = OptionsPanel.class,
            method = "getWindowedAndFullscreenResolutions",
            optional = true
    )
    public static class AllResolutionsPatch {
        public static void Postfix(ArrayList<DisplayOption> __result) {
            injectCurrentDeviceOption(__result);
        }
    }

    @SpirePatch2(
            clz = OptionsPanel.class,
            method = "initalizeDisplayOptionsIfNull",
            optional = true
    )
    public static class EnsureDisplayOptionsNonEmptyPatch {
        public static void Postfix() {
            int w = Gdx.graphics != null && Gdx.graphics.getWidth() > 0 ? Gdx.graphics.getWidth() : Settings.WIDTH;
            int h = Gdx.graphics != null && Gdx.graphics.getHeight() > 0 ? Gdx.graphics.getHeight() : Settings.HEIGHT;
            Settings.displayOptions = ensureLiveDisplayOptions(Settings.displayOptions, w, h);
            if (Settings.displayIndex < 0 || Settings.displayIndex >= Settings.displayOptions.size()) {
                Settings.displayIndex = 0;
            }
        }
    }

    @SpirePatch2(
            clz = DropdownMenu.class,
            method = "setSelectedIndex",
            paramtypez = {int.class},
            optional = true
    )
    public static class EmptyDropdownGuardPatch {
        public static SpireReturn<Void> Prefix(DropdownMenu __instance) {
            if (__instance == null || __instance.rows == null || __instance.rows.isEmpty()) {
                return SpireReturn.Return();
            }
            return SpireReturn.Continue();
        }
    }
}
