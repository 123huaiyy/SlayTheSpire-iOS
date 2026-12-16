package com.badlogic.gdx.backends.lwjgl;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Array;
import io.sts1ios.gdx.GdxSdlGraphics;
import io.sts1ios.gdx.GdxSdlNatives;

public class LwjglApplicationConfiguration {
    public static boolean disableAudio;
    public boolean useGL30 = false;
    public int gles30ContextMajorVersion = 3;
    public int gles30ContextMinorVersion = 0;
    public int r = 8, g = 8, b = 8, a = 8;
    public int depth = 24, stencil = 8;
    public int samples = 0;
    public int width = 1280;
    public int height = 720;
    public int x = -1, y = -1;
    public boolean fullscreen = true;
    public int overrideDensity = -1;
    public boolean vSyncEnabled = true;
    public String title = "Slay the Spire";
    public boolean forceExit = true;
    public boolean resizable = true;
    public int audioDeviceSimultaneousSources = 32;
    public int audioDeviceBufferSize = 512;
    public int audioDeviceBufferCount = 9;
    public Color initialBackgroundColor = Color.BLACK;
    public int foregroundFPS = 60;
    public int backgroundFPS = 30;
    public boolean allowSoftwareMode = false;
    public String preferencesDirectory = "preferences/";
    public Files.FileType preferencesFileType = Files.FileType.Local;
    public LwjglGraphics.SetDisplayModeCallback setDisplayModeCallback;
    public boolean useHDPI = true;
    Array<String> iconPaths = new Array<>();
    Array<Files.FileType> iconFileTypes = new Array<>();

    public void addIcon(String path, Files.FileType fileType) {
        iconPaths.add(path);
        iconFileTypes.add(fileType);
    }

    public void setFromDisplayMode(Graphics.DisplayMode mode) {
        if (mode != null) {
            this.width = mode.width;
            this.height = mode.height;
            this.fullscreen = true;
        }
    }

    public static Graphics.DisplayMode getDesktopDisplayMode() {
        int w = GdxSdlNatives.areNativesAvailable() ? Math.max(GdxSdlNatives.nativeGetDrawableWidth(), 1) : 1280;
        int h = GdxSdlNatives.areNativesAvailable() ? Math.max(GdxSdlNatives.nativeGetDrawableHeight(), 1) : 720;
        return new GdxSdlGraphics.SdlDisplayMode(w, h, 60, 32);
    }

    public static Graphics.DisplayMode[] getDisplayModes() {
        return new Graphics.DisplayMode[]{getDesktopDisplayMode()};
    }
}
