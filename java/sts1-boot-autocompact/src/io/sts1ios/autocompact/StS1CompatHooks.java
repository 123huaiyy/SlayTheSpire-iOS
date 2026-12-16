package io.sts1ios.autocompact;

import io.sts1ios.gdx.GdxSdlNatives;
import io.sts1ios.gdx.JavaSoundClipShim;
import java.io.File;

/**
 * Runtime targets for desktop API calls rewritten by ModCompatRewriter.
 */
public final class StS1CompatHooks {
    private StS1CompatHooks() {}

    public static void showMessageDialog(Object parent, Object message) {
        GdxSdlNatives.log("[Mod Dialog] " + message);
    }

    public static void showMessageDialog(Object parent, Object message, String title, int type) {
        GdxSdlNatives.log("[Mod Dialog][" + title + "] " + message);
    }

    public static int showConfirmDialog(Object parent, Object message) {
        GdxSdlNatives.log("[Mod Confirm] " + message);
        return 0; // YES_OPTION
    }

    public static int showConfirmDialog(Object parent, Object message, String title, int optionType) {
        GdxSdlNatives.log("[Mod Confirm][" + title + "] " + message);
        return 0;
    }

    public static boolean isDesktopSupported() {
        return false;
    }

    public static void openUrl(Object desktopOrNull, Object uri) {
        GdxSdlNatives.log("[Mod Desktop.browse ignored] " + uri);
    }

    public static void openFile(Object desktopOrNull, File file) {
        GdxSdlNatives.log("[Mod Desktop.open ignored] " + file);
    }

    public static int getScreenResolution() {
        return 96;
    }

    public static Object getClip() {
        return JavaSoundClipShim.getClip();
    }

    public static String normalizeAssetPath(String raw) {
        if (raw == null || raw.isEmpty() || raw.indexOf('\\') < 0) return raw;
        if (raw.contains(":\\") || raw.contains("\\\\") || raw.endsWith(".png") || raw.endsWith(".jpg")
            || raw.endsWith(".json") || raw.endsWith(".atlas") || raw.endsWith(".ogg")
            || raw.endsWith(".mp3") || raw.endsWith(".wav") || raw.endsWith(".glsl")
            || raw.endsWith(".vs") || raw.endsWith(".fs") || raw.contains("\\")) {
            return raw.replace('\\', '/');
        }
        return raw;
    }
}
