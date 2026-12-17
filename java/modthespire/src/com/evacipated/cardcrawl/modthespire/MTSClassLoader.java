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
    public URL getResource(String name) {
        URL url = findResource(name);
        if (url != null) {
            return url;
        }
        return parent != null ? parent.getResource(name) : null;
    }

    @Override
    public java.util.Enumeration<URL> getResources(String name) throws IOException {
        java.util.Vector<URL> all = new java.util.Vector<>();
        java.util.Enumeration<URL> mine = findResources(name);
        while (mine.hasMoreElements()) {
            all.add(mine.nextElement());
        }
        if (parent != null) {
            java.util.Enumeration<URL> parents = parent.getResources(name);
            while (parents.hasMoreElements()) {
                all.add(parents.nextElement());
            }
        }
        return all.elements();
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        if (resources.containsKey(name)) {
            return new ByteArrayInputStream(resources.get(name));
        }
        InputStream in = super.getResourceAsStream(name);
        if (in != null) {
            return in;
        }
        return parent != null ? parent.getResourceAsStream(name) : null;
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
        // Always delegate ONLY exact shimmed host/LibGDX/LWJGL/Steam/Discord bridge classes to parent!
        // Note: io.sts1ios.compat.* (runtime-compat mod) and remaining com.codedisaster.steamworks.* live inside child URLs!
        if (name.startsWith("io.sts1ios.gdx.")
            || name.startsWith("io.sts1ios.boot.")
            || name.startsWith("io.sts1ios.autocompact.")
            || name.startsWith("com.badlogic.gdx.")
            || name.startsWith("org.lwjgl.")
            || name.startsWith("com.codedisaster.steamworks.SteamAPI")
            || name.startsWith("com.codedisaster.steamworks.SteamException")
            || name.startsWith("com.codedisaster.steamworks.SteamSharedLibraryLoader")
            || name.startsWith("net.arikia.dev.drpc.DiscordRPC")
            || name.startsWith("net.arikia.dev.drpc.DiscordEventHandlers")
            || name.startsWith("net.arikia.dev.drpc.DiscordRichPresence")
            || name.startsWith("javafx.util.")
            || name.startsWith("sun.misc.")) {
            try {
                return parent.loadClass(name);
            } catch (ClassNotFoundException ignored) {
                // Fall through so child JARs can provide any non-shimmed siblings (e.g. custom GDX/steam classes)
            }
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
