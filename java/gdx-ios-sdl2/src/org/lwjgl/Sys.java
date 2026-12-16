package org.lwjgl;

public final class Sys {
    public static String getVersion() { return "2.9.3-ios"; }
    public static long getTimerResolution() { return 1000L; }
    public static long getTime() { return System.currentTimeMillis(); }
    public static boolean openURL(String url) { return false; }
}
