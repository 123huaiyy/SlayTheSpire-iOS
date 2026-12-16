package com.badlogic.gdx.utils;

public class GdxNativesLoader {
    public static boolean disableNativesLoading = true;
    private static boolean nativesLoaded = true;

    public static synchronized void load() {
        nativesLoaded = true;
    }
}
