package org.lwjgl.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import org.lwjgl.opengl.Display;

public final class Mouse {
    public static int getX() { return Gdx.input != null ? Gdx.input.getX() : 0; }
    public static int getY() {
        int h = Display.getHeight();
        return Gdx.input != null ? Math.max(0, h - Gdx.input.getY()) : 0;
    }
    public static int getDX() { return Gdx.input != null ? Gdx.input.getDeltaX() : 0; }
    public static int getDY() { return Gdx.input != null ? -Gdx.input.getDeltaY() : 0; }
    public static boolean isButtonDown(int button) { return Gdx.input != null && Gdx.input.isButtonPressed(button); }
    public static void setCursorPosition(int x, int y) {
        if (Gdx.input != null) Gdx.input.setCursorPosition(x, Display.getHeight() - y);
    }
    public static boolean isCreated() { return true; }
    public static void create() {}
    public static void destroy() {}
    public static void poll() {}
    public static boolean next() { return false; }
    public static void setGrabbed(boolean grabbed) {}
    public static boolean isGrabbed() { return false; }
    public static int getDWheel() { return 0; }
    public static int getButtonCount() { return 3; }
}
