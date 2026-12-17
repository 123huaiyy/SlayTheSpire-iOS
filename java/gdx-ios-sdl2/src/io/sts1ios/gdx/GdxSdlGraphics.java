package io.sts1ios.gdx;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.GL30;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.glutils.GLVersion;

public class GdxSdlGraphics implements Graphics {
    private final GdxSdlGL20 gl20;
    private GLVersion glVersion;
    private int width;
    private int height;
    private float deltaTime = 1f / 60f;
    private long lastFrameNs = System.nanoTime();
    private long frameId;
    private int fps;
    private int fpsFrames;
    private long fpsWindowStartNs = System.nanoTime();

    public GdxSdlGraphics() {
        this.gl20 = GdxSdlNatives.areNativesAvailable() ? new GdxSdlGL20() : GdxSdlGL20.createForHostTest();
        refreshSize();
    }

    public void initGL() {
        String ver = gl20.glGetString(GL20.GL_VERSION);
        String vend = gl20.glGetString(GL20.GL_VENDOR);
        String rend = gl20.glGetString(GL20.GL_RENDERER);
        this.glVersion = new GLVersion(com.badlogic.gdx.Application.ApplicationType.iOS, ver, vend, rend);
        refreshSize();
    }

    public void refreshSize() {
        if (GdxSdlNatives.areNativesAvailable()) {
            this.width = Math.max(GdxSdlNatives.nativeGetDrawableWidth(), 1);
            this.height = Math.max(GdxSdlNatives.nativeGetDrawableHeight(), 1);
        } else {
            this.width = 1280;
            this.height = 720;
        }
    }

    public void updateFrameTimings() {
        long now = System.nanoTime();
        deltaTime = Math.min((now - lastFrameNs) / 1_000_000_000.0f, 0.1f);
        lastFrameNs = now;
        frameId++;
        fpsFrames++;
        if (now - fpsWindowStartNs >= 1_000_000_000L) {
            fps = fpsFrames;
            fpsFrames = 0;
            fpsWindowStartNs = now;
        }
    }

    @Override public boolean isGL30Available() { return false; }
    @Override public GL20 getGL20() { return gl20; }
    @Override public GL30 getGL30() { return null; }
    @Override public int getWidth() { return width; }
    @Override public int getHeight() { return height; }
    @Override public int getBackBufferWidth() { return width; }
    @Override public int getBackBufferHeight() { return height; }
    @Override public long getFrameId() { return frameId; }
    @Override public float getDeltaTime() { return deltaTime; }
    @Override public float getRawDeltaTime() { return deltaTime; }
    @Override public int getFramesPerSecond() { return fps; }
    @Override public GraphicsType getType() { return GraphicsType.iOSGL; }
    @Override public GLVersion getGLVersion() { return glVersion; }
    @Override public float getPpiX() { return 326f; }
    @Override public float getPpiY() { return 326f; }
    @Override public float getPpcX() { return 128f; }
    @Override public float getPpcY() { return 128f; }
    @Override public float getDensity() { return GdxSdlNatives.areNativesAvailable() ? Math.max(GdxSdlNatives.nativeGetDisplayScale() * 0.5f, 1.0f) : 1.0f; }
    @Override public boolean supportsDisplayModeChange() { return false; }
    @Override public Monitor getPrimaryMonitor() { return new SdlMonitor(0, 0, "iOS Display"); }
    @Override public Monitor getMonitor() { return getPrimaryMonitor(); }
    @Override public Monitor[] getMonitors() { return new Monitor[]{getPrimaryMonitor()}; }
    @Override public DisplayMode[] getDisplayModes() { return new DisplayMode[]{getDisplayMode()}; }
    @Override public DisplayMode[] getDisplayModes(Monitor monitor) { return getDisplayModes(); }
    @Override public DisplayMode getDisplayMode() { return new SdlDisplayMode(width, height, 60, 32); }
    @Override public DisplayMode getDisplayMode(Monitor monitor) { return getDisplayMode(); }
    @Override public boolean setFullscreenMode(DisplayMode displayMode) { return true; }
    @Override public boolean setWindowedMode(int width, int height) { return true; }
    @Override public void setTitle(String title) {}
    @Override public void setUndecorated(boolean undecorated) {}
    @Override public void setResizable(boolean resizable) {}
    @Override public void setVSync(boolean vsync) {}
    @Override public BufferFormat getBufferFormat() { return new BufferFormat(8, 8, 8, 8, 24, 8, 0, false); }
    @Override public boolean supportsExtension(String extension) { return false; }
    @Override public void setContinuousRendering(boolean isContinuous) {}
    @Override public boolean isContinuousRendering() { return true; }
    @Override public void requestRendering() {}
    @Override public boolean isFullscreen() { return true; }
    @Override public Cursor newCursor(Pixmap pixmap, int xHotspot, int yHotspot) { return new Cursor() { @Override public void dispose() {} }; }
    @Override public void setCursor(Cursor cursor) {}
    @Override public void setSystemCursor(Cursor.SystemCursor systemCursor) {}

    public static final class SdlDisplayMode extends DisplayMode {
        public SdlDisplayMode(int w, int h, int hz, int bpp) {
            super(w, h, hz, bpp);
        }
    }

    public static final class SdlMonitor extends Monitor {
        public SdlMonitor(int vx, int vy, String name) {
            super(vx, vy, name);
        }
    }
}
