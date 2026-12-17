package com.megacrit.cardcrawl.core;

public class DisplayConfig {
    private int width = 1280;
    private int height = 720;
    private int fps_limit = 60;
    private boolean isFullscreen = true;
    private boolean wfs = true;
    private boolean vsync = true;

    private DisplayConfig(int width, int height, int fpsLimit, boolean isFullscreen, boolean wfs, boolean vsync) {
        this.width = width;
        this.height = height;
        this.fps_limit = fpsLimit;
        this.isFullscreen = isFullscreen;
        this.wfs = wfs;
        this.vsync = vsync;
    }

    public static DisplayConfig readConfig() {
        return new DisplayConfig(1280, 720, 60, true, true, true);
    }

    public static void writeDisplayConfigFile(int w, int h, int fps, boolean fs, boolean wfs, boolean vsync) {}

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getMaxFPS() { return fps_limit; }
    public boolean getIsFullscreen() { return isFullscreen; }
    public boolean getWFS() { return wfs; }
    public boolean getIsVsync() { return vsync; }
}
