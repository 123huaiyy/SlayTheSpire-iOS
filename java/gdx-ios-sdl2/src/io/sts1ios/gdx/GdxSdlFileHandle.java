package io.sts1ios.gdx;

import com.badlogic.gdx.Files.FileType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Case-tolerant, backslash-normalized iOS FileHandle for desktop StS1 assets & mods.
 */
public class GdxSdlFileHandle extends FileHandle {
    public GdxSdlFileHandle(String fileName, FileType type) {
        super(resolveNormalized(fileName, type), type);
    }

    public GdxSdlFileHandle(File file, FileType type) {
        super(resolveFile(file, type), type);
    }

    private static String resolveNormalized(String path, FileType type) {
        String norm = GdxSdlFiles.normalizePath(path);
        if (type == FileType.Local || type == FileType.External) {
            File direct = new File(baseFor(type), norm);
            if (direct.exists()) return norm;
            File matched = findCaseInsensitive(new File(baseFor(type)), norm);
            if (matched != null) {
                String basePath = new File(baseFor(type)).getAbsolutePath();
                String full = matched.getAbsolutePath();
                if (full.startsWith(basePath + "/")) return full.substring(basePath.length() + 1);
            }
        } else if (type == FileType.Absolute) {
            File direct = new File(norm);
            if (!direct.exists() && norm.startsWith("/")) {
                File matched = findCaseInsensitive(new File("/"), norm.substring(1));
                if (matched != null) return matched.getAbsolutePath();
            }
        }
        return norm;
    }

    private static File resolveFile(File f, FileType type) {
        if (f == null) return null;
        return new File(resolveNormalized(f.getPath(), type));
    }

    private static String baseFor(FileType type) {
        if (Gdx.files != null) {
            return type == FileType.External ? Gdx.files.getExternalStoragePath() : Gdx.files.getLocalStoragePath();
        }
        return System.getProperty("sts1.ios.documents", System.getProperty("user.dir", "."));
    }

    @Override
    public File file() {
        if (type == FileType.External) return new File(baseFor(FileType.External), file.getPath());
        if (type == FileType.Local) return new File(baseFor(FileType.Local), file.getPath());
        return super.file();
    }

    @Override
    public boolean exists() {
        if (type == FileType.Internal) {
            if (file().exists()) return true;
            if (openClasspath(file.getPath()) != null) return true;
            return false;
        }
        return super.exists();
    }

    @Override
    public InputStream read() {
        if (type == FileType.Internal) {
            File f = file();
            if (f.isFile()) {
                try { return new FileInputStream(f); } catch (Exception ignored) {}
            }
            InputStream cp = openClasspath(file.getPath());
            if (cp != null) return cp;
            throw new GdxRuntimeException("File not found: " + file + " (Internal)");
        }
        return super.read();
    }

    @Override
    public long length() {
        if (type == FileType.Internal && !file().exists()) {
            try (InputStream in = openClasspath(file.getPath())) {
                if (in == null) return 0;
                long total = 0;
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) total += n;
                return total;
            } catch (Exception e) {
                return 0;
            }
        }
        return super.length();
    }

    private static InputStream openClasspath(String norm) {
        String p = norm.startsWith("/") ? norm : "/" + norm;
        String stripped = norm.startsWith("/") ? norm.substring(1) : norm;
        InputStream in = GdxSdlFileHandle.class.getResourceAsStream(p);
        if (in != null) return in;
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl != null) {
            in = cl.getResourceAsStream(stripped);
            if (in != null) return in;
        }
        if (Gdx.app != null && Gdx.app.getApplicationListener() != null) {
            ClassLoader appCl = Gdx.app.getApplicationListener().getClass().getClassLoader();
            if (appCl != null && appCl != cl) {
                in = appCl.getResourceAsStream(stripped);
                if (in != null) return in;
            }
        }
        return ClassLoader.getSystemResourceAsStream(stripped);
    }

    private static File findCaseInsensitive(File root, String rel) {
        String[] parts = rel.split("/");
        File cur = root;
        for (String part : parts) {
            if (part.isEmpty() || ".".equals(part)) continue;
            if ("..".equals(part)) { cur = cur.getParentFile(); if (cur == null) return null; continue; }
            File exact = new File(cur, part);
            if (exact.exists()) {
                cur = exact;
                continue;
            }
            File[] kids = cur.listFiles();
            if (kids == null) return null;
            File match = null;
            for (File k : kids) {
                if (k.getName().equalsIgnoreCase(part)) {
                    match = k;
                    break;
                }
            }
            if (match == null) return null;
            cur = match;
        }
        return cur;
    }

    @Override public FileHandle child(String name) {
        String childPath = file.getPath().isEmpty() ? GdxSdlFiles.normalizePath(name) : (GdxSdlFiles.normalizePath(file.getPath()) + "/" + GdxSdlFiles.normalizePath(name));
        return new GdxSdlFileHandle(childPath, type);
    }

    @Override public FileHandle parent() {
        File p = file.getParentFile();
        return new GdxSdlFileHandle(p == null ? "" : p.getPath(), type);
    }

    @Override public FileHandle sibling(String name) {
        return parent().child(name);
    }
}
