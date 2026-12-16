package io.sts1ios.gdx;

import com.badlogic.gdx.Preferences;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class GdxSdlPreferences implements Preferences {
    private final File file;
    private final Map<String, String> values = new HashMap<>();

    public GdxSdlPreferences(String name) {
        String docs = System.getProperty("sts1.ios.documents", System.getProperty("user.dir", "."));
        File dir = new File(docs, ".prefs");
        if (!dir.exists()) dir.mkdirs();
        this.file = new File(dir, name);
        load();
    }

    private synchronized void load() {
        if (!file.isFile()) return;
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            props.loadFromXML(in);
            for (String k : props.stringPropertyNames()) {
                values.put(k, props.getProperty(k));
            }
        } catch (Throwable ignored) {}
    }

    @Override public synchronized Preferences putBoolean(String k, boolean v) { values.put(k, Boolean.toString(v)); return this; }
    @Override public synchronized Preferences putInteger(String k, int v) { values.put(k, Integer.toString(v)); return this; }
    @Override public synchronized Preferences putLong(String k, long v) { values.put(k, Long.toString(v)); return this; }
    @Override public synchronized Preferences putFloat(String k, float v) { values.put(k, Float.toString(v)); return this; }
    @Override public synchronized Preferences putString(String k, String v) { values.put(k, v == null ? "" : v); return this; }
    @Override public synchronized Preferences put(Map<String, ?> vals) {
        if (vals != null) for (Map.Entry<String, ?> e : vals.entrySet()) values.put(e.getKey(), String.valueOf(e.getValue()));
        return this;
    }
    @Override public synchronized boolean getBoolean(String k) { return getBoolean(k, false); }
    @Override public synchronized int getInteger(String k) { return getInteger(k, 0); }
    @Override public synchronized long getLong(String k) { return getLong(k, 0L); }
    @Override public synchronized float getFloat(String k) { return getFloat(k, 0f); }
    @Override public synchronized String getString(String k) { return getString(k, ""); }
    @Override public synchronized boolean getBoolean(String k, boolean def) { return values.containsKey(k) ? Boolean.parseBoolean(values.get(k)) : def; }
    @Override public synchronized int getInteger(String k, int def) { try { return values.containsKey(k) ? Integer.parseInt(values.get(k)) : def; } catch (Exception e) { return def; } }
    @Override public synchronized long getLong(String k, long def) { try { return values.containsKey(k) ? Long.parseLong(values.get(k)) : def; } catch (Exception e) { return def; } }
    @Override public synchronized float getFloat(String k, float def) { try { return values.containsKey(k) ? Float.parseFloat(values.get(k)) : def; } catch (Exception e) { return def; } }
    @Override public synchronized String getString(String k, String def) { return values.containsKey(k) ? values.get(k) : def; }
    @Override public synchronized Map<String, ?> get() { return new HashMap<>(values); }
    @Override public synchronized boolean contains(String k) { return values.containsKey(k); }
    @Override public synchronized void clear() { values.clear(); }
    @Override public synchronized void remove(String k) { values.remove(k); }

    @Override
    public synchronized void flush() {
        Properties props = new Properties();
        for (Map.Entry<String, String> e : values.entrySet()) {
            props.setProperty(e.getKey(), e.getValue());
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            props.storeToXML(out, null);
        } catch (Throwable ignored) {}
    }
}
