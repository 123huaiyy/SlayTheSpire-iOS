package org.lwjgl.opengl;

import com.badlogic.gdx.Gdx;
import io.sts1ios.gdx.GdxSdlNatives;
import org.lwjgl.LWJGLException;

public final class Display {
    private static String title = "Slay the Spire";
    private static DisplayMode mode = new DisplayMode(1280, 720, 32, 60);

    public static DisplayMode getDisplayMode() {
        return new DisplayMode(getWidth(), getHeight(), 32, 60);
    }

    public static DisplayMode getDesktopDisplayMode() {
        return getDisplayMode();
    }

    public static DisplayMode[] getAvailableDisplayModes() throws LWJGLException {
        return new DisplayMode[]{getDisplayMode()};
    }

    public static void setDisplayMode(DisplayMode m) throws LWJGLException {
        if (m != null) mode = m;
    }

    public static int getWidth() {
        if (Gdx.graphics != null) return Math.max(Gdx.graphics.getWidth(), 1);
        return GdxSdlNatives.areNativesAvailable() ? Math.max(GdxSdlNatives.nativeGetDrawableWidth(), 1) : mode.getWidth();
    }

    public static int getHeight() {
        if (Gdx.graphics != null) return Math.max(Gdx.graphics.getHeight(), 1);
        return GdxSdlNatives.areNativesAvailable() ? Math.max(GdxSdlNatives.nativeGetDrawableHeight(), 1) : mode.getHeight();
    }

    public static void setTitle(String newTitle) {
        if (newTitle != null) title = newTitle;
    }

    public static String getTitle() { return title; }
    public static boolean isFullscreen() { return true; }
    public static void setFullscreen(boolean fs) {}
    public static void setResizable(boolean r) {}
    public static boolean isResizable() { return true; }
    public static void setVSyncEnabled(boolean sync) {}
    public static void setLocation(int x, int y) {}
    public static int setIcon(java.nio.ByteBuffer[] icons) { return 0; }
    public static boolean isActive() { return true; }
    public static boolean isVisible() { return true; }
    public static boolean isCloseRequested() { return false; }
    public static boolean isCreated() { return true; }
    public static void update() {}
    public static void sync(int fps) {}
    public static void processMessages() {}
    public static void destroy() {}
}
