package org.lwjgl.input;

import org.lwjgl.LWJGLException;

public final class Controllers {
    public static void create() throws LWJGLException {}
    public static void destroy() {}
    public static boolean isCreated() { return false; }
    public static void poll() {}
    public static int getControllerCount() { return 0; }
    public static boolean next() { return false; }
}
