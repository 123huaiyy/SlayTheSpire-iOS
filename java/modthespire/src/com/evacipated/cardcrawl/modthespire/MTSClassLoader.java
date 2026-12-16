package com.evacipated.cardcrawl.modthespire;

import javassist.ByteArrayClassPath;
import javassist.ClassPool;
import javassist.CtClass;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.ProtectionDomain;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;

/**
 * iOS/OpenJDK 8-28 compatible MTSClassLoader.
 * Removes legacy sun.misc.URLClassPath / definePackageInternal reflection while keeping
 * corepatches byte-map precedence, parent delegation to gdx-ios-sdl2 / StS1SystemClassLoader,
 * and dynamic override delta support.
 */
public class MTSClassLoader extends URLClassLoader {
    private final ClassLoader parent;
    private final Map<String, byte[]> classes = new HashMap<>();
    private final Map<String, Class<?>> definedClasses = new HashMap<>();
    private final Map<String, byte[]> resources = new HashMap<>();

    public MTSClassLoader(InputStream stream, URL[] urls, ClassLoader parent) throws IOException {
        super(urls, null);
        this.parent = parent;
        if (stream != null) {
            loadJarStream(stream);
        }
    }

    public void loadOverrideJarStream(InputStream stream) throws IOException {
        if (stream != null) {
            loadJarStream(stream);
        }
    }

    private void loadJarStream(InputStream stream) throws IOException {
        try (JarInputStream is = new JarInputStream(stream)) {
            JarEntry entry = is.getNextJarEntry();
            while (entry != null) {
                if (!entry.isDirectory()) {
                    if (entry.getName().endsWith(".class")) {
                        String className = entry.getName().substring(0, entry.getName().length() - 6).replace('/', '.');
                        classes.put(className, bufferStream(is));
                    } else {
                        resources.put(entry.getName(), bufferStream(is));
                    }
                }
                entry = is.getNextJarEntry();
            }
        }
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        if (resources.containsKey(name)) {
            return new ByteArrayInputStream(resources.get(name));
        }
        return super.getResourceAsStream(name);
    }

    private static byte[] bufferStream(InputStream is) throws IOException {
        ByteArrayOutputStream byteStream = new ByteArrayOutputStream(8192);
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) {
            byteStream.write(buf, 0, n);
        }
        return byteStream.toByteArray();
    }

    @Override
    public void addURL(URL url) {
        super.addURL(url);
    }

    @Override
    public Class<?> loadClass(String name) throws ClassNotFoundException {
        if ("org.apache.logging.log4j.core.lookup.JndiLookup".equals(name)) {
            throw new ClassNotFoundException(name);
        }
        // Always delegate iOS platform, bridge, LibGDX backend, LWJGL, and Steam/Discord shims to parent!
        if (name.startsWith("io.sts1ios.")
            || name.startsWith("com.badlogic.gdx.backends.lwjgl.")
            || "com.badlogic.gdx.utils.GdxNativesLoader".equals(name)
            || "com.badlogic.gdx.utils.SharedLibraryLoader".equals(name)
            || name.startsWith("org.lwjgl.")
            || name.startsWith("com.codedisaster.steamworks.")
            || name.startsWith("net.arikia.dev.drpc.")
            || name.startsWith("javafx.util.")
            || name.startsWith("sun.misc.")) {
            return parent.loadClass(name);
        }
        // Check pre-injected bytecode overrides (corepatches + cached patched delta classes)
        Class<?> loaded = findLoadedClass(name);
        if (loaded != null) {
            return loaded;
        }
        if (classes.containsKey(name)) {
            return findClass(name);
        }
        if ("com.megacrit.cardcrawl.desktop.DesktopLauncher".equals(name)
            || name.startsWith("com.google.gson")) {
            return findClass(name);
        }
        try {
            return super.findClass(name);
        } catch (ClassNotFoundException ignored) {
            return parent.loadClass(name);
        }
    }

    @Override
    public Class<?> findClass(String name) throws ClassNotFoundException {
        Class<?> ret = definedClasses.get(name);
        if (ret != null) {
            return ret;
        }
        byte[] classBytes = classes.remove(name);
        if (classBytes != null) {
            int dot = name.lastIndexOf('.');
            if (dot > 0) {
                String pkgname = name.substring(0, dot);
                if (getPackage(pkgname) == null) {
                    try { definePackage(pkgname, null, null, null, null, null, null, null); } catch (IllegalArgumentException ignored) {}
                }
            }
            ret = defineClass(name, classBytes, 0, classBytes.length, (ProtectionDomain) null);
            definedClasses.put(name, ret);
            return ret;
        }
        ret = super.findClass(name);
        definedClasses.put(name, ret);
        return ret;
    }

    public void addStreamToClassPool(ClassPool pool) {
        for (Map.Entry<String, byte[]> entry : classes.entrySet()) {
            pool.insertClassPath(new ByteArrayClassPath(entry.getKey(), entry.getValue()));
        }
    }

    public void registerPackage(CtClass cls) {
        String pkgname = cls.getPackageName();
        if (pkgname == null || getPackage(pkgname) != null) {
            return;
        }
        try {
            definePackage(pkgname, null, null, null, null, null, null, null);
        } catch (IllegalArgumentException ignored) {
        }
    }
}
