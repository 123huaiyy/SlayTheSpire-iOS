package org.lwjgl.opengl;

import com.badlogic.gdx.Gdx;

public final class GL30 {
    public static final int GL_FRAMEBUFFER = 0x8D40;
    public static final int GL_COLOR_ATTACHMENT0 = 0x8CE0;
    public static void glBindFramebuffer(int target, int fb) { if (Gdx.gl20 != null) Gdx.gl20.glBindFramebuffer(target, fb); }
    public static int glGenFramebuffers() { return Gdx.gl20 != null ? Gdx.gl20.glGenFramebuffer() : 0; }
    public static void glDeleteFramebuffers(int fb) { if (Gdx.gl20 != null) Gdx.gl20.glDeleteFramebuffer(fb); }
    public static void glGenerateMipmap(int target) { if (Gdx.gl20 != null) Gdx.gl20.glGenerateMipmap(target); }
}
