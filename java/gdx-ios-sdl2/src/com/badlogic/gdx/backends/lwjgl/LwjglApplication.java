package com.badlogic.gdx.backends.lwjgl;

import com.badlogic.gdx.ApplicationListener;
import io.sts1ios.gdx.GdxSdlApplication;

public class LwjglApplication extends GdxSdlApplication {
    public LwjglApplication(ApplicationListener listener) {
        this(listener, new LwjglApplicationConfiguration());
    }

    public LwjglApplication(ApplicationListener listener, String title, int width, int height) {
        this(listener, createConfig(title, width, height));
    }

    public LwjglApplication(ApplicationListener listener, LwjglApplicationConfiguration config) {
        super(listener);
    }

    private static LwjglApplicationConfiguration createConfig(String title, int w, int h) {
        LwjglApplicationConfiguration cfg = new LwjglApplicationConfiguration();
        cfg.title = title;
        cfg.width = w;
        cfg.height = h;
        return cfg;
    }
}
