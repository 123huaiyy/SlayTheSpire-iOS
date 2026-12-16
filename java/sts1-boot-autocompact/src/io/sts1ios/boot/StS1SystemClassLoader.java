package io.sts1ios.boot;

import java.net.URL;
import java.net.URLClassLoader;

/**
 * Custom system ClassLoader extending URLClassLoader so ModTheSpire works identically
 * on OpenJDK 17/21/28 Mobile Zero (avoiding Java 9+ AppClassLoader cast failures).
 */
public class StS1SystemClassLoader extends URLClassLoader {
    public StS1SystemClassLoader(ClassLoader parent) {
        super(new URL[0], parent);
    }

    @Override
    public void addURL(URL url) {
        super.addURL(url);
    }

    protected void appendToClassPathForInstrumentation(String jar) {
        try {
            addURL(new java.io.File(jar).toURI().toURL());
        } catch (Exception ignored) {
        }
    }
}
