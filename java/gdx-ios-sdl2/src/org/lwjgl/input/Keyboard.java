package org.lwjgl.input;

import com.badlogic.gdx.Gdx;

public final class Keyboard {
    public static final int KEY_NONE = 0;
    public static final int KEY_ESCAPE = 1;
    public static final int KEY_TAB = 15;
    public static final int KEY_RETURN = 28;
    public static final int KEY_LCONTROL = 29;
    public static final int KEY_LSHIFT = 42;
    public static final int KEY_RSHIFT = 54;
    public static final int KEY_SPACE = 57;
    public static final int KEY_F1 = 59;

    public static boolean isKeyDown(int lwjglKey) {
        if (Gdx.input == null) return false;
        return Gdx.input.isKeyPressed(lwjglToGdx(lwjglKey));
    }

    private static int lwjglToGdx(int k) {
        switch (k) {
            case KEY_ESCAPE: return 131;
            case KEY_TAB: return 61;
            case KEY_RETURN: return 66;
            case KEY_SPACE: return 62;
            case KEY_LSHIFT: return 59;
            case KEY_RSHIFT: return 60;
            case KEY_LCONTROL: return 129;
            case KEY_F1: return 244;
            default: return k;
        }
    }

    public static void enableRepeatEvents(boolean enable) {}
    public static boolean isCreated() { return true; }
    public static void create() {}
    public static void destroy() {}
    public static void poll() {}
    public static boolean next() { return false; }
}
