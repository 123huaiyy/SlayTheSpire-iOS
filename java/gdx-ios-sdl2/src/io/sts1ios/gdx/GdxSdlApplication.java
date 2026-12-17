package io.sts1ios.gdx;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.ApplicationLogger;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.LifecycleListener;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Clipboard;
import java.util.HashMap;
import java.util.Map;

public class GdxSdlApplication implements Application {
    private final ApplicationListener listener;
    private final GdxSdlGraphics graphics;
    private final GdxSdlInput input;
    private final GdxSdlAudio audio;
    private final GdxSdlFiles files;
    private final GdxSdlNet net;
    private final GdxSdlClipboard clipboard;
    private final Array<Runnable> runnables = new Array<>();
    private final Array<Runnable> executedRunnables = new Array<>();
    private final Array<LifecycleListener> lifecycleListeners = new Array<>();
    private final Map<String, Preferences> preferences = new HashMap<>();
    private int logLevel = LOG_INFO;
    private ApplicationLogger logger = new DefaultLogger();
    private volatile boolean running = true;
    private boolean firstFrameRendered;

    public GdxSdlApplication(ApplicationListener listener) {
        this.listener = listener;
        Gdx.app = this;

        if (GdxSdlNatives.areNativesAvailable()) {
            GdxSdlNatives.nativeInitGlContext();
            GdxSdlNatives.nativeMakeGlCurrent();
        }

        this.graphics = new GdxSdlGraphics();
        this.input = new GdxSdlInput(graphics);
        this.audio = new GdxSdlAudio();
        this.files = new GdxSdlFiles();
        this.net = new GdxSdlNet();
        this.clipboard = new GdxSdlClipboard();

        Gdx.graphics = graphics;
        Gdx.gl = graphics.getGL20();
        Gdx.gl20 = graphics.getGL20();
        Gdx.gl30 = null;
        Gdx.input = input;
        Gdx.audio = audio;
        Gdx.files = files;
        Gdx.net = net;

        if (GdxSdlNatives.areNativesAvailable()) {
            graphics.initGL();
        }
        GdxSdlNatives.loadTouchConfig();

        mainLoop();
    }

    private void mainLoop() {
        GdxSdlNatives.setLoadingProgress(95, "正在加载游戏资源...");
        listener.create();
        syncViewportAndResize(graphics.getWidth(), graphics.getHeight());

        while (running) {
            GdxSdlNatives.nativeWaitVsync();
            GdxSdlNatives.nativeMakeGlCurrent();

            graphics.updateFrameTimings();
            input.processEvents(this);

            synchronized (runnables) {
                executedRunnables.clear();
                executedRunnables.addAll(runnables);
                runnables.clear();
            }
            for (int i = 0; i < executedRunnables.size; i++) {
                try { executedRunnables.get(i).run(); } catch (Throwable t) { t.printStackTrace(); }
            }

            listener.render();
            GdxSdlNatives.nativeSwapBuffers();

            if (!firstFrameRendered) {
                firstFrameRendered = true;
                GdxSdlNatives.setLoadingProgress(100, "进入游戏");
            }
        }

        synchronized (lifecycleListeners) {
            for (LifecycleListener l : lifecycleListeners) l.pause();
            for (LifecycleListener l : lifecycleListeners) l.dispose();
        }
        listener.pause();
        listener.dispose();
        audio.dispose();
    }

    public void onPauseFromHost() {
        audio.pause();
        synchronized (lifecycleListeners) {
            for (LifecycleListener l : lifecycleListeners) l.pause();
        }
        postRunnable(listener::pause);
    }

    public void onResumeFromHost() {
        audio.resume();
        synchronized (lifecycleListeners) {
            for (LifecycleListener l : lifecycleListeners) l.resume();
        }
        postRunnable(listener::resume);
    }

    public void onResizeFromHost(int w, int h) {
        graphics.refreshSize();
        syncViewportAndResize(graphics.getWidth(), graphics.getHeight());
    }

    /**
     * Restores the full backbuffer glViewport after ApplicationListener.create()
     * (CardCrawlGame.create() calls FitViewport.apply() before any resize, leaving
     * glViewport at 0,0,0,0 and CardCrawlGame.resize() is a no-op).
     */
    private void syncViewportAndResize(int width, int height) {
        if (graphics != null) {
            int bbW = graphics.getBackBufferWidth();
            int bbH = graphics.getBackBufferHeight();
            if (bbW <= 0) bbW = width;
            if (bbH <= 0) bbH = height;
            GL20 gl = Gdx.gl20;
            if (gl == null) gl = Gdx.gl;
            if (gl == null) gl = graphics.getGL20();
            if (gl != null && bbW > 0 && bbH > 0) {
                gl.glViewport(0, 0, bbW, bbH);
            }
        }
        if (listener != null) {
            listener.resize(width, height);
        }
    }

    @Override public ApplicationListener getApplicationListener() { return listener; }
    @Override public Graphics getGraphics() { return graphics; }
    @Override public Audio getAudio() { return audio; }
    @Override public Input getInput() { return input; }
    @Override public Files getFiles() { return files; }
    @Override public Net getNet() { return net; }
    @Override public void log(String tag, String msg) { if (logLevel >= LOG_INFO) logger.log(tag, msg); }
    @Override public void log(String tag, String msg, Throwable ex) { if (logLevel >= LOG_INFO) logger.log(tag, msg, ex); }
    @Override public void error(String tag, String msg) { if (logLevel >= LOG_ERROR) logger.error(tag, msg); }
    @Override public void error(String tag, String msg, Throwable ex) { if (logLevel >= LOG_ERROR) logger.error(tag, msg, ex); }
    @Override public void debug(String tag, String msg) { if (logLevel >= LOG_DEBUG) logger.debug(tag, msg); }
    @Override public void debug(String tag, String msg, Throwable ex) { if (logLevel >= LOG_DEBUG) logger.debug(tag, msg, ex); }
    @Override public void setLogLevel(int logLevel) { this.logLevel = logLevel; }
    @Override public int getLogLevel() { return logLevel; }
    @Override public void setApplicationLogger(ApplicationLogger applicationLogger) { this.logger = applicationLogger; }
    @Override public ApplicationLogger getApplicationLogger() { return logger; }
    @Override public ApplicationType getType() { return ApplicationType.Desktop; } // Preserve desktop compatibility for mods checking Gdx.app.getType()
    @Override public int getVersion() { return 0; }
    @Override public long getJavaHeap() { return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory(); }
    @Override public long getNativeHeap() { return GdxSdlNatives.areNativesAvailable() ? GdxSdlNatives.nativeGetMemoryFootprintBytes() : 0L; }
    @Override public Preferences getPreferences(String name) {
        return preferences.computeIfAbsent(name, GdxSdlPreferences::new);
    }
    @Override public Clipboard getClipboard() { return clipboard; }
    @Override public void postRunnable(Runnable runnable) { synchronized (runnables) { runnables.add(runnable); } }
    @Override public void exit() { running = false; }
    @Override public void addLifecycleListener(LifecycleListener listener) { synchronized (lifecycleListeners) { lifecycleListeners.add(listener); } }
    @Override public void removeLifecycleListener(LifecycleListener listener) { synchronized (lifecycleListeners) { lifecycleListeners.removeValue(listener, true); } }

    private static final class DefaultLogger implements ApplicationLogger {
        @Override public void log(String tag, String msg) { System.out.println("[" + tag + "] " + msg); }
        @Override public void log(String tag, String msg, Throwable ex) { System.out.println("[" + tag + "] " + msg); ex.printStackTrace(); }
        @Override public void error(String tag, String msg) { System.err.println("[ERROR][" + tag + "] " + msg); }
        @Override public void error(String tag, String msg, Throwable ex) { System.err.println("[ERROR][" + tag + "] " + msg); ex.printStackTrace(); }
        @Override public void debug(String tag, String msg) { System.out.println("[DEBUG][" + tag + "] " + msg); }
        @Override public void debug(String tag, String msg, Throwable ex) { System.out.println("[DEBUG][" + tag + "] " + msg); ex.printStackTrace(); }
    }
}
