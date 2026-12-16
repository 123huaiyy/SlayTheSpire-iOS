package org.lwjgl.opengl;

import com.badlogic.gdx.Gdx;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public final class GL20 {
    public static void glUseProgram(int p) { if (Gdx.gl20 != null) Gdx.gl20.glUseProgram(p); }
    public static int glGetUniformLocation(int p, CharSequence name) { return Gdx.gl20 != null ? Gdx.gl20.glGetUniformLocation(p, name.toString()) : -1; }
    public static void glUniform1i(int l, int v) { if (Gdx.gl20 != null) Gdx.gl20.glUniform1i(l, v); }
    public static void glUniform1f(int l, float v) { if (Gdx.gl20 != null) Gdx.gl20.glUniform1f(l, v); }
    public static void glUniform2f(int l, float x, float y) { if (Gdx.gl20 != null) Gdx.gl20.glUniform2f(l, x, y); }
    public static void glUniform3f(int l, float x, float y, float z) { if (Gdx.gl20 != null) Gdx.gl20.glUniform3f(l, x, y, z); }
    public static void glUniform4f(int l, float x, float y, float z, float w) { if (Gdx.gl20 != null) Gdx.gl20.glUniform4f(l, x, y, z, w); }
    public static void glUniformMatrix4(int l, boolean tr, FloatBuffer buf) { if (Gdx.gl20 != null && buf != null) Gdx.gl20.glUniformMatrix4fv(l, 1, tr, buf); }
    public static void glBlendEquation(int mode) { if (Gdx.gl20 != null) Gdx.gl20.glBlendEquation(mode); }
    public static void glBlendFuncSeparate(int sr, int dr, int sa, int da) { if (Gdx.gl20 != null) Gdx.gl20.glBlendFuncSeparate(sr, dr, sa, da); }
}
