package com.badlogic.gdx.utils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.zip.CRC32;

public class SharedLibraryLoader {
    public static boolean isWindows = false;
    public static boolean isLinux = false;
    public static boolean isMac = false;
    public static boolean isIos = true;
    public static boolean isAndroid = false;
    public static boolean isARM = true;
    public static boolean is64Bit = true;
    public static String abi = "arm64";
    private static final HashSet<String> loadedLibraries = new HashSet<>();

    public SharedLibraryLoader() {
    }

    public SharedLibraryLoader(String nativesJar) {
    }

    public String crc(InputStream input) {
        if (input == null) return "";
        CRC32 crc = new CRC32();
        byte[] buf = new byte[4096];
        try {
            int n;
            while ((n = input.read(buf)) != -1) crc.update(buf, 0, n);
        } catch (IOException ignored) {
        }
        return Long.toString(crc.getValue(), 16);
    }

    public String mapLibraryName(String libraryName) {
        return "lib" + libraryName + ".a";
    }

    public void load(String libraryName) {
        if (libraryName == null || libraryName.isEmpty()) return;
        synchronized (SharedLibraryLoader.class) {
            if (loadedLibraries.contains(libraryName)) return;
            loadedLibraries.add(libraryName);
        }
        if (!"false".equals(System.getProperty("sts1.ios.natives", "true"))) {
            String mapped = libraryName.endsWith("64")
                    ? libraryName.substring(0, libraryName.length() - 2)
                    : libraryName;
            try {
                System.loadLibrary(mapped);
            } catch (UnsatisfiedLinkError ignored) {
            }
        }
    }

    public File extractFile(String sourcePath, String dirName) throws IOException {
        return new File(sourcePath);
    }

    public void extractFileTo(String sourcePath, File dir) throws IOException {
    }

    public static synchronized void setLoaded(String libraryName) {
        loadedLibraries.add(libraryName);
    }

    public static synchronized boolean isLoaded(String libraryName) {
        return loadedLibraries.contains(libraryName);
    }
}
