package io.sts1ios.gdx;

import com.google.gson.Gson;
import java.io.File;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class GdxSdlNatives {
    // -1 = unknown (deferred until first check after RegisterNatives), 0 = unavailable, 1 = available
    private static volatile int nativesState = -1;
    private static volatile TouchConfig touchConfig = new TouchConfig();
    private static final List<Runnable> touchConfigListeners = new CopyOnWriteArrayList<>();
    private static final List<Runnable> modControlListeners = new CopyOnWriteArrayList<>();

    public static final class TouchConfig {
        public boolean touchLiftEnabled = true;
        public String retapAction = "putDown"; // putDown | play | none
        public int liftHeightPercent = 50;
        public boolean twoFingerInspect = true;
        public boolean hideEnemyPanelWhileTargeting = true;
        public int targetFpsMode = 0;
        public boolean autoThermalGuard = true;
        public String renderResolutionMode = "native";
        public boolean autoHideGear = true;
        public boolean showHotkeyBar = true;
    }

    static {
        loadTouchConfig();
        if ("false".equals(System.getProperty("sts1.ios.natives", "true"))) {
            nativesState = 0;
        } else {
            // Try loading builtin static libs cleanly; under LiveContainer RegisterNatives binds them ahead of time.
            for (String lib : new String[]{"sts1ios", "gdx", "gdx-freetype"}) {
                try { System.loadLibrary(lib); } catch (UnsatisfiedLinkError ignored) {}
            }
        }
    }

    private GdxSdlNatives() {
    }

    public static boolean areNativesAvailable() {
        int s = nativesState;
        if (s != -1) {
            return s == 1;
        }
        try {
            nativeGetDrawableWidth();
            nativesState = 1;
            return true;
        } catch (UnsatisfiedLinkError t) {
            nativesState = 0;
            return false;
        }
    }

    public static void setNativesAvailableForTest(boolean available) {
        nativesState = available ? 1 : 0;
    }

    public static TouchConfig getTouchConfig() {
        return touchConfig;
    }

    public static void addTouchConfigListener(Runnable listener) {
        if (listener != null) touchConfigListeners.add(listener);
    }

    public static void addModControlListener(Runnable listener) {
        if (listener != null) modControlListeners.add(listener);
    }

    public static void loadTouchConfig() {
        try {
            String docs = System.getProperty("sts1.ios.documents", System.getProperty("user.dir", "."));
            File cfg = new File(docs, "sts1_touch_config.json");
            if (cfg.isFile() && cfg.length() > 0 && cfg.length() < 256 * 1024) {
                try (FileReader reader = new FileReader(cfg)) {
                    TouchConfig parsed = new Gson().fromJson(reader, TouchConfig.class);
                    if (parsed != null) {
                        if (parsed.retapAction == null || parsed.retapAction.isEmpty()) parsed.retapAction = "putDown";
                        if (parsed.liftHeightPercent < 0) parsed.liftHeightPercent = 0;
                        if (parsed.liftHeightPercent > 100) parsed.liftHeightPercent = 100;
                        touchConfig = parsed;
                        applyTouchConfigToSystemProperties(parsed);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void applyTouchConfigToSystemProperties(TouchConfig cfg) {
        if (cfg == null) return;
        System.setProperty("sts1.touch.tap_to_lift", String.valueOf(cfg.touchLiftEnabled));
        System.setProperty("sts1.touch.card_lift_pct", String.valueOf(cfg.liftHeightPercent));
        String retap = "release";
        if ("play".equalsIgnoreCase(cfg.retapAction)) retap = "play";
        else if ("none".equalsIgnoreCase(cfg.retapAction)) retap = "none";
        System.setProperty("sts1.touch.card_retap_action", retap);
        System.setProperty("sts1.touch.hide_enemy_intent", String.valueOf(cfg.hideEnemyPanelWhileTargeting));
    }

    // Called from native C when user modifies Quick Settings in SwiftUI
    public static void onTouchConfigChanged() {
        loadTouchConfig();
        for (Runnable r : touchConfigListeners) {
            try { r.run(); } catch (Throwable ignored) {}
        }
    }

    // Called from native C when user changes Mod toggles/quarantine in SwiftUI
    public static void onModControlChanged() {
        for (Runnable r : modControlListeners) {
            try { r.run(); } catch (Throwable ignored) {}
        }
    }

    public static void log(String msg) {
        if (msg == null) return;
        System.out.println("[sts1-java] " + msg);
        if (areNativesAvailable()) {
            try { nativeLog(msg); } catch (UnsatisfiedLinkError ignored) { nativesState = 0; }
        }
    }

    public static void setLoadingProgress(int pct, String msg) {
        if (areNativesAvailable()) {
            try { nativeSetLoadingProgress(pct, msg == null ? "" : msg); }
            catch (UnsatisfiedLinkError ignored) { nativesState = 0; }
        }
    }

    public static void showFatalError(String title, String msg) {
        if (areNativesAvailable()) {
            try { nativeShowFatalError(title == null ? "Error" : title, msg == null ? "" : msg); }
            catch (UnsatisfiedLinkError ignored) { nativesState = 0; }
        }
    }

    public static native int nativeInitGlContext();
    public static native int nativeMakeGlCurrent();
    public static native void nativeSwapBuffers();
    public static native void nativeWaitVsync();
    public static native int nativeGetDrawableWidth();
    public static native int nativeGetDrawableHeight();
    public static native float nativeGetDisplayScale();
    public static native void nativeGetSafeInsets(int[] out4);
    public static native int nativeGetDefaultFramebuffer();
    public static native boolean nativePollEvent(int[] outInts, float[] outFloats);
    public static native void nativeShowKeyboard(String initialText);
    public static native void nativeHideKeyboard();
    public static native String nativeGetClipboard();
    public static native void nativeSetClipboard(String text);
    public static native void nativeSetLoadingProgress(int pct, String msg);
    public static native void nativeShowFatalError(String title, String msg);
    public static native void nativeLog(String msg);
    public static native long nativeGetMemoryFootprintBytes();
}
