package io.sts1ios.gdx;

import com.google.gson.Gson;
import java.io.File;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class GdxSdlNatives {
    private static volatile boolean nativesAvailable = true;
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
        try {
            if (!"false".equals(System.getProperty("sts1.ios.natives", "true"))) {
                // In iOS static builds, JNI_OnLoad_sts1ios / Java_io_sts1ios_* are linked into main executable
                loadTouchConfig();
            }
        } catch (Throwable t) {
            nativesAvailable = false;
        }
    }

    private GdxSdlNatives() {
    }

    public static boolean areNativesAvailable() {
        return nativesAvailable;
    }

    public static void setNativesAvailableForTest(boolean available) {
        nativesAvailable = available;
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
                    }
                }
            }
        } catch (Throwable ignored) {
        }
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
        if (nativesAvailable) {
            try { nativeLog(msg); } catch (UnsatisfiedLinkError ignored) { nativesAvailable = false; }
        }
    }

    public static void setLoadingProgress(int pct, String msg) {
        if (nativesAvailable) {
            try { nativeSetLoadingProgress(pct, msg == null ? "" : msg); }
            catch (UnsatisfiedLinkError ignored) { nativesAvailable = false; }
        }
    }

    public static void showFatalError(String title, String msg) {
        if (nativesAvailable) {
            try { nativeShowFatalError(title == null ? "Error" : title, msg == null ? "" : msg); }
            catch (UnsatisfiedLinkError ignored) { nativesAvailable = false; }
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
