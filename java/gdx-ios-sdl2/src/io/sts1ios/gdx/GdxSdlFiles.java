package io.sts1ios.gdx;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.files.FileHandle;
import java.io.File;

public class GdxSdlFiles implements Files {
    private final String localBase;
    private final String externalBase;

    public GdxSdlFiles() {
        String docs = System.getProperty("sts1.ios.documents", System.getProperty("user.dir", "."));
        this.localBase = ensureTrailingSlash(docs);
        this.externalBase = ensureTrailingSlash(docs);
    }

    private static String ensureTrailingSlash(String s) {
        String n = normalizePath(s);
        return n.endsWith("/") ? n : (n + "/");
    }

    public static String normalizePath(String path) {
        if (path == null) return "";
        String p = path.replace('\\', '/');
        while (p.contains("//")) p = p.replace("//", "/");
        boolean leadingSlash = p.startsWith("/");
        String[] parts = p.split("/");
        java.util.ArrayList<String> out = new java.util.ArrayList<>(parts.length);
        for (String seg : parts) {
            if (seg.isEmpty() || ".".equals(seg)) {
                continue;
            }
            if ("..".equals(seg)) {
                if (!out.isEmpty() && !"..".equals(out.get(out.size() - 1)) && !out.get(out.size() - 1).endsWith(":")) {
                    out.remove(out.size() - 1);
                } else if (!leadingSlash) {
                    out.add("..");
                }
            } else {
                out.add(seg);
            }
        }
        String joined = String.join("/", out);
        return leadingSlash ? ("/" + joined) : joined;
    }

    @Override public FileHandle getFileHandle(String path, FileType type) { return new GdxSdlFileHandle(normalizePath(path), type); }
    @Override public FileHandle classpath(String path) { return new GdxSdlFileHandle(normalizePath(path), FileType.Classpath); }
    @Override public FileHandle internal(String path) { return new GdxSdlFileHandle(normalizePath(path), FileType.Internal); }
    @Override public FileHandle external(String path) { return new GdxSdlFileHandle(normalizePath(path), FileType.External); }
    @Override public FileHandle absolute(String path) { return new GdxSdlFileHandle(normalizePath(path), FileType.Absolute); }
    @Override public FileHandle local(String path) { return new GdxSdlFileHandle(normalizePath(path), FileType.Local); }
    @Override public String getExternalStoragePath() { return externalBase; }
    @Override public boolean isExternalStorageAvailable() { return true; }
    @Override public String getLocalStoragePath() { return localBase; }
    @Override public boolean isLocalStorageAvailable() { return true; }
}
