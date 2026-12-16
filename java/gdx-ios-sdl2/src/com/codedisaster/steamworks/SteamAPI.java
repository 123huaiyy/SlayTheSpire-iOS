package com.codedisaster.steamworks;

import java.io.PrintStream;

public class SteamAPI {
    public static void loadLibraries() throws SteamException {}
    public static void loadLibraries(String libraryPath) throws SteamException {}
    public static void skipLoadLibraries() {}
    public static boolean restartAppIfNecessary(int ownAppID) throws SteamException { return false; }
    public static boolean init() throws SteamException { return false; }
    public static void shutdown() {}
    public static boolean isSteamRunning() { return false; }
    public static boolean isSteamRunning(boolean checkNative) { return false; }
    public static void printDebugInfo(PrintStream stream) {
        if (stream != null) stream.println("SteamAPI: managed natively via StS1-iOS SwiftUI Steam Hub (646570)");
    }
    static boolean isIsNativeAPILoaded() { return false; }
    public static void releaseCurrentThreadMemory() {}
    public static void runCallbacks() {}
}
