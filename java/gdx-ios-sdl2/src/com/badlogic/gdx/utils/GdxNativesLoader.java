package com.badlogic.gdx.utils;

public class GdxNativesLoader {
    public static boolean disableNativesLoading = false;
    private static boolean nativesLoaded = false;

    public static synchronized void load() {
        if (nativesLoaded) return;
        nativesLoaded = true;
        if ("false".equals(System.getProperty("sts1.ios.natives", "true"))) {
            return;
        }
        try {
            System.loadLibrary("gdx");
        } catch (UnsatisfiedLinkError ignored) {
        }
    }
}
