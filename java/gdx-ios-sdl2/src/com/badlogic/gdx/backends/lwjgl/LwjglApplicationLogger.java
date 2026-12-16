package com.badlogic.gdx.backends.lwjgl;

import com.badlogic.gdx.ApplicationLogger;

public class LwjglApplicationLogger implements ApplicationLogger {
    @Override public void log(String tag, String msg) { System.out.println("[" + tag + "] " + msg); }
    @Override public void log(String tag, String msg, Throwable ex) { System.out.println("[" + tag + "] " + msg); ex.printStackTrace(); }
    @Override public void error(String tag, String msg) { System.err.println("[ERROR][" + tag + "] " + msg); }
    @Override public void error(String tag, String msg, Throwable ex) { System.err.println("[ERROR][" + tag + "] " + msg); ex.printStackTrace(); }
    @Override public void debug(String tag, String msg) { System.out.println("[DEBUG][" + tag + "] " + msg); }
    @Override public void debug(String tag, String msg, Throwable ex) { System.out.println("[DEBUG][" + tag + "] " + msg); ex.printStackTrace(); }
}
