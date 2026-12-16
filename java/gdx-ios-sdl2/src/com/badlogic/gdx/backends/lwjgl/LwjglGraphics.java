package com.badlogic.gdx.backends.lwjgl;

import io.sts1ios.gdx.GdxSdlGraphics;

public class LwjglGraphics extends GdxSdlGraphics {
    public interface SetDisplayModeCallback {
        LwjglApplicationConfiguration onFailure(LwjglApplicationConfiguration initialConfig);
    }
}
