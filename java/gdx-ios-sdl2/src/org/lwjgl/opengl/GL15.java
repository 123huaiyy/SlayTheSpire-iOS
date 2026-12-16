package org.lwjgl.opengl;

import com.badlogic.gdx.Gdx;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public final class GL15 {
    public static int glGenBuffers() { return Gdx.gl20 != null ? Gdx.gl20.glGenBuffer() : 0; }
    public static void glBindBuffer(int target, int buf) { if (Gdx.gl20 != null) Gdx.gl20.glBindBuffer(target, buf); }
    public static void glBufferData(int target, FloatBuffer data, int usage) {
        if (Gdx.gl20 != null && data != null) Gdx.gl20.glBufferData(target, data.remaining() << 2, data, usage);
    }
    public static void glBufferData(int target, ByteBuffer data, int usage) {
        if (Gdx.gl20 != null && data != null) Gdx.gl20.glBufferData(target, data.remaining(), data, usage);
    }
    public static void glDeleteBuffers(int buf) { if (Gdx.gl20 != null) Gdx.gl20.glDeleteBuffer(buf); }
}
