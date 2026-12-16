package org.lwjgl.opengl;

import com.badlogic.gdx.Gdx;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public final class GL11 {
    public static final int GL_TRUE = 1, GL_FALSE = 0;
    public static final int GL_TEXTURE_2D = 0x0DE1;
    public static final int GL_RGBA = 0x1908, GL_RGB = 0x1907, GL_UNSIGNED_BYTE = 0x1401;
    public static final int GL_BLEND = 0x0BE2, GL_SCISSOR_TEST = 0x0C11, GL_STENCIL_TEST = 0x0B90, GL_DEPTH_TEST = 0x0B71;
    public static final int GL_SRC_ALPHA = 0x0302, GL_ONE_MINUS_SRC_ALPHA = 0x0303, GL_ONE = 1, GL_ZERO = 0;
    public static final int GL_COLOR_BUFFER_BIT = 0x4000, GL_DEPTH_BUFFER_BIT = 0x0100, GL_STENCIL_BUFFER_BIT = 0x0400;
    public static final int GL_NEAREST = 0x2600, GL_LINEAR = 0x2601, GL_TEXTURE_MIN_FILTER = 0x2801, GL_TEXTURE_MAG_FILTER = 0x2800;

    public static void glEnable(int cap) { if (Gdx.gl != null) Gdx.gl.glEnable(cap); }
    public static void glDisable(int cap) { if (Gdx.gl != null) Gdx.gl.glDisable(cap); }
    public static boolean glIsEnabled(int cap) { return Gdx.gl20 != null && Gdx.gl20.glIsEnabled(cap); }
    public static void glBindTexture(int target, int tex) { if (Gdx.gl != null) Gdx.gl.glBindTexture(target, tex); }
    public static int glGenTextures() { return Gdx.gl != null ? Gdx.gl.glGenTexture() : 0; }
    public static void glGenTextures(IntBuffer bufs) { if (Gdx.gl != null && bufs != null) Gdx.gl.glGenTextures(bufs.remaining(), bufs); }
    public static void glDeleteTextures(int tex) { if (Gdx.gl != null) Gdx.gl.glDeleteTexture(tex); }
    public static void glDeleteTextures(IntBuffer bufs) { if (Gdx.gl != null && bufs != null) Gdx.gl.glDeleteTextures(bufs.remaining(), bufs); }
    public static void glViewport(int x, int y, int w, int h) { if (Gdx.gl != null) Gdx.gl.glViewport(x, y, w, h); }
    public static void glScissor(int x, int y, int w, int h) { if (Gdx.gl != null) Gdx.gl.glScissor(x, y, w, h); }
    public static void glClearColor(float r, float g, float b, float a) { if (Gdx.gl != null) Gdx.gl.glClearColor(r, g, b, a); }
    public static void glClear(int mask) { if (Gdx.gl != null) Gdx.gl.glClear(mask); }
    public static void glBlendFunc(int s, int d) { if (Gdx.gl != null) Gdx.gl.glBlendFunc(s, d); }
    public static void glColorMask(boolean r, boolean g, boolean b, boolean a) { if (Gdx.gl != null) Gdx.gl.glColorMask(r, g, b, a); }
    public static void glDepthMask(boolean f) { if (Gdx.gl != null) Gdx.gl.glDepthMask(f); }
    public static void glStencilMask(int m) { if (Gdx.gl != null) Gdx.gl.glStencilMask(m); }
    public static void glStencilFunc(int f, int ref, int m) { if (Gdx.gl != null) Gdx.gl.glStencilFunc(f, ref, m); }
    public static void glStencilOp(int fail, int zf, int zp) { if (Gdx.gl != null) Gdx.gl.glStencilOp(fail, zf, zp); }
    public static void glGetInteger(int pname, IntBuffer params) { if (Gdx.gl != null) Gdx.gl.glGetIntegerv(pname, params); }
    public static int glGetInteger(int pname) {
        IntBuffer b = org.lwjgl.BufferUtils.createIntBuffer(16);
        if (Gdx.gl != null) Gdx.gl.glGetIntegerv(pname, b);
        return b.get(0);
    }
    public static String glGetString(int name) { return Gdx.gl != null ? Gdx.gl.glGetString(name) : ""; }
    public static int glGetError() { return Gdx.gl != null ? Gdx.gl.glGetError() : 0; }
    public static void glTexParameteri(int t, int pn, int p) { if (Gdx.gl20 != null) Gdx.gl20.glTexParameteri(t, pn, p); }
    public static void glReadPixels(int x, int y, int w, int h, int fmt, int type, ByteBuffer pixels) {
        if (Gdx.gl != null) Gdx.gl.glReadPixels(x, y, w, h, fmt, type, pixels);
    }
    public static void glPushMatrix() {}
    public static void glPopMatrix() {}
}
