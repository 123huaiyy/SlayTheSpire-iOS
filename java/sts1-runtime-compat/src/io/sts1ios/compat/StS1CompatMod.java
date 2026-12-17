package io.sts1ios.compat;

import com.evacipated.cardcrawl.modthespire.lib.SpireInitializer;
import com.megacrit.cardcrawl.core.Settings;
import io.sts1ios.gdx.GdxSdlNatives;

/**
 * Runtime compatibility and iOS UX enhancement mod bundled into StS1-iOS.
 * Loaded automatically by ModTheSpire alongside user mods (excluded from quarantine).
 */
@SpireInitializer
public class StS1CompatMod {
    public static final String MOD_ID = "sts1-runtime-compat";
    private static volatile boolean initialized = false;

    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        GdxSdlNatives.loadTouchConfig();
        GdxSdlNatives.addTouchConfigListener(StS1CompatMod::applyInitialRuntimeSettings);
        applyInitialRuntimeSettings();
        System.out.println("[StS1Compat] Runtime compatibility layer initialized (touch="
                + Settings.isTouchScreen + ", fullscreen=" + isFullscreenEnabled() + ")");
    }

    public static void applyInitialRuntimeSettings() {
        boolean tapToLift = readBoolProp("sts1.touch.tap_to_lift", true);
        Settings.isTouchScreen = tapToLift;
        Settings.TOUCHSCREEN_ENABLED = tapToLift;
        Settings.isMobile = true;
    }

    public static boolean isFullscreenEnabled() {
        return readBoolProp("sts1.display.fullscreen", true);
    }

    public static boolean readBoolProp(String key, boolean defaultValue) {
        String raw = System.getProperty(key);
        if (raw == null || raw.trim().isEmpty()) {
            return defaultValue;
        }
        String norm = raw.trim().toLowerCase();
        if ("1".equals(norm) || "true".equals(norm) || "yes".equals(norm)) {
            return true;
        }
        if ("0".equals(norm) || "false".equals(norm) || "no".equals(norm)) {
            return false;
        }
        return defaultValue;
    }

    public static int readIntProp(String key, int defaultValue, int min, int max) {
        String raw = System.getProperty(key);
        if (raw == null || raw.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            if (val < min) return min;
            if (val > max) return max;
            return val;
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }
}
